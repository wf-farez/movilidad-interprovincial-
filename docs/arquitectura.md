# Arquitectura

## Componentes

| Componente | Tecnología | Responsabilidad |
|---|---|---|
| API | Spring Boot 4.1, Java 21 (hilos virtuales) | Única fuente de verdad. Reglas de negocio, seguridad, tiempo real |
| Base de datos | PostgreSQL 17 + PostGIS 3.5 | Datos y consultas geoespaciales. Migraciones con Flyway |
| App móvil | Flutter + MapLibre (pendiente) | Pasajero y modo conductor en la misma app, según el rol |
| Panel web | Angular o React + MapLibre GL JS (pendiente) | Gestión de la cooperativa |
| Mapas | Tiles vectoriales de OpenFreeMap (OSM) | Sin claves ni costo |
| Trazado de rutas | OSRM (desde el panel) | Calcula la línea sobre la vía entre paradas y se guarda en `ruta.trazado` |
| Búsqueda de lugares | Nominatim o Photon (desde el panel) | Ubicar paradas nuevas; se guarda el `osm_id` |

Los clientes nunca escriben en la base directamente: todo pasa por el API. Esto corrige el
problema de la v1, donde el panel usaba Spring Boot y la app usaba Supabase por separado.

## Módulos del backend

El código está organizado por funcionalidad, no por capas técnicas:

```
ec.movilidad
├── auth       Registro, login, emisión de JWT, usuario actual
├── usuarios   Usuario y roles
├── catalogo   Cooperativas, paradas, rutas (con paradas ordenadas y trazado), unidades
├── viajes     Viajes programados, búsqueda origen → destino, asientos
├── boletos    Compra, cancelación, validación por QR, manifiesto
├── tracking   GPS, cálculo de avance y hora estimada, WebSocket
├── feedback   Comunicados, reportes de incidentes, calificaciones
├── admin      Endpoints del panel de cooperativa
├── config     Seguridad, WebSocket, OpenAPI, datos demo
└── common     Errores (RFC 9457), utilidades geográficas, zona horaria
```

## Modelo de datos

```
cooperativa 1──* ruta 1──* ruta_parada *──1 parada
     │            │
     │            └──* viaje *──1 unidad *──1 cooperativa
     │                  │  └──1 usuario (conductor)
     │                  ├──* posicion_viaje
     │                  ├──* boleto *──1 usuario (pasajero)
     │                  │      └──0..1 calificacion
     │                  └──* reporte
     └──* comunicado
```

Decisiones clave:

- **`ruta_parada`** guarda el orden, los minutos y la tarifa acumulados desde el origen. Con eso
  el precio y los horarios de cualquier tramo se calculan restando, y un mismo bus sirve para
  viajes intermedios.
- **Coordenadas en `geography(…, 4326)`**, el mismo sistema que OpenStreetMap. Las distancias
  salen en metros sin conversiones.
- **Índice único parcial** `boleto (viaje_id, asiento) WHERE estado <> 'CANCELADO'`: la base de
  datos impide vender el mismo asiento dos veces, incluso con compras simultáneas.
- **Índice GiST** en `parada.ubicacion` para la búsqueda de paradas cercanas.

## Seguridad

- JWT firmado con HS256, emitido por el propio API (`spring-security-oauth2-resource-server`).
  Claims: `sub` (id), `rol`, `coop` (cooperativa del personal).
- Roles: `PASAJERO`, `CONDUCTOR`, `ADMIN_COOPERATIVA`, `SUPERADMIN`.
- El registro abierto solo crea pasajeros. Conductores y administradores los crea un administrador.
- Aislamiento por cooperativa: un administrador solo puede leer y cambiar datos de la suya.
- Contraseñas con BCrypt.

## API

Documentación interactiva en `/swagger-ui.html`.

| Ruta | Quién | Para qué |
|---|---|---|
| `POST /api/auth/registro`, `/login` | Todos | Crear cuenta de pasajero, iniciar sesión |
| `GET /api/auth/yo` | Con sesión | Perfil |
| `GET /api/publico/cooperativas`, `/paradas`, `/paradas/cercanas`, `/rutas`, `/rutas/{id}` | Todos | Catálogo y mapa |
| `GET /api/publico/viajes/buscar?origenId&destinoId&fecha` | Todos | Buscar viajes de un tramo |
| `GET /api/publico/viajes/{id}`, `/asientos`, `/recorrido` | Todos | Detalle, mapa de asientos, estela del bus |
| `GET /api/publico/comunicados` | Todos | Avisos vigentes |
| `POST /api/boletos`, `GET /mios`, `POST /{id}/cancelar`, `/{id}/calificacion` | Pasajero | Boletos |
| `POST /api/viajes/{id}/reportes` | Pasajero con boleto | Reportar un incidente |
| `GET /api/conductor/viajes`, `POST /viajes/{id}/iniciar`, `/finalizar`, `/posicion`, `GET /viajes/{id}/pasajeros`, `POST /abordaje` | Conductor | Operación del viaje |
| `/api/admin/unidades`, `/paradas`, `/rutas`, `/conductores` | Admin | Catálogo de la cooperativa |
| `/api/admin/viajes`, `/viajes/programar`, `/viajes/{id}/retraso`, `/cancelar`, `/pasajeros` | Admin | Horarios y operación |
| `/api/admin/comunicados`, `/reportes`, `/resumen` | Admin | Comunicación y métricas |

## Tiempo real

1. El conductor envía `POST /api/conductor/viajes/{id}/posicion` cada 10 a 15 segundos.
2. El API guarda el punto y calcula con PostGIS (`ST_LineLocatePoint`) qué fracción de la ruta
   lleva recorrida.
3. `CalculadoraEta` interpola los minutos programados en ese punto, deduce el retraso y estima
   la hora de llegada a cada parada que falta.
4. El resultado se publica por STOMP en `/topic/viajes/{id}`. La app del pasajero y el panel
   se suscriben y mueven el bus en el mapa.

Los cambios de estado, retrasos anunciados y cancelaciones viajan por el mismo canal. Los
comunicados nuevos se publican en `/topic/cooperativas/{id}/comunicados`.

El broker es el simple en memoria de Spring, suficiente para una instancia. Para escalar a
varias instancias se cambia por un relay a RabbitMQ o Redis sin tocar los clientes.

## Pruebas

- Unitarias: `CalculadoraEtaTest`.
- Integración: `ApiIntegrationTest` levanta PostGIS real con Testcontainers y prueba búsqueda
  por tramos, venta doble de asiento, permisos por rol y cooperativa, validaciones y el flujo
  completo de GPS con horas estimadas.
- CI: GitHub Actions corre `./mvnw verify` en cada push.

## Etapas siguientes

1. **App Flutter**: búsqueda, mapa con MapLibre, asientos, boletos con QR, seguimiento en vivo,
   modo conductor con GPS en segundo plano y lector de QR.
2. **Panel web**: CRUD, editor de rutas sobre el mapa con trazado por OSRM, tablero en vivo
   de la flota.
3. **Despliegue**: API en Render o Fly.io, base en Neon o Supabase (PostGIS), panel en Vercel o
   Cloudflare Pages, app como APK y versión web.
4. **Extras**: pagos en modo sandbox, notificaciones push (FCM) cuando se acerca el bus,
   exportación GTFS de rutas y horarios, asientos por tramo (vender el mismo asiento a dos
   pasajeros cuyos tramos no se cruzan).
