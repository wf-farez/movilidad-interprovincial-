# Movilidad interprovincial v2

Plataforma para consultar rutas, horarios y comprar boletos de buses intercantonales e
interprovinciales en Ecuador, con seguimiento del bus en tiempo real sobre mapas de OpenStreetMap.

Es la segunda versión, rehecha desde cero, del sistema de mi trabajo de titulación
(Universidad de Cuenca, 2024), que usaba Angular + Spring Boot para el panel y FlutterFlow +
Supabase + Google Maps para la app móvil.

## Qué hace

- **Pasajeros:** buscan viajes entre dos paradas cualesquiera (también tramos intermedios: un bus
  Cuenca - Machala sirve para ir de Girón a Santa Isabel), eligen asiento, compran y reciben un
  boleto con código QR, siguen el bus en vivo con hora estimada de llegada, reportan incidentes y
  califican el viaje.
- **Conductores:** ven sus viajes, los inician y finalizan, envían su posición GPS y validan el QR
  de cada pasajero al subir.
- **Cooperativas:** gestionan flota, rutas con trazado, paradas, conductores y horarios (en lote),
  anuncian retrasos y comunicados, y revisan reportes, manifiestos y calificaciones.

## Arquitectura

```
App Flutter (pasajero y conductor)      Panel web (cooperativas)
          │ REST + WebSocket                 │ REST + WebSocket
          └───────────────┬──────────────────┘
                          ▼
              API Spring Boot 4 · Java 21
         JWT · OpenAPI · STOMP sobre WebSocket
                          ▼
                PostgreSQL 17 + PostGIS
```

Mapas en los clientes con MapLibre y tiles de OpenFreeMap (datos de OpenStreetMap). Sin Google Maps.
Detalle en [docs/arquitectura.md](docs/arquitectura.md).

## Estado

| Parte | Estado |
|---|---|
| API (backend/) | Lista: catálogo, búsqueda, boletos, GPS en vivo con ETA, panel de cooperativa, tests |
| App Flutter (app/) | Lista: búsqueda, asientos, boletos con QR, seguimiento en vivo, modo conductor |
| Panel web (web/) | Listo: tablero en vivo, viajes, editor de rutas con OSRM, paradas con Nominatim, flota, comunicados, reportes |
| Docker | Listo: `docker compose up --build` levanta base, API, panel y app |
| Despliegue público | Pendiente |

## Probarlo en local con Docker

Solo necesitas Docker. Un comando levanta toda la plataforma:

```bash
docker compose up --build
```

| Servicio | URL |
|---|---|
| Panel de cooperativas (Angular) | http://localhost:4200 |
| App de pasajeros y conductores (Flutter web) | http://localhost:8081 |
| API + Swagger | http://localhost:8080/swagger-ui.html |
| PostgreSQL + PostGIS | localhost:5433 (usuario y clave `movilidad`) |

La primera vez tarda varios minutos porque compila el backend, el panel y la app. Para
detener todo: `docker compose down` (agrega `-v` para borrar también la base de datos).

### Si algo no abre

- Revisa el estado con `docker compose ps`: los cuatro servicios deben estar `running` y el
  API `healthy` (tarda unos 30 segundos en arrancar).
- **Puerto ocupado** (error `port is already allocated`): cambia el puerto con una variable,
  por ejemplo `PANEL_PORT=4300 API_PORT=9090 docker compose up --build`.
- **Windows:** si clonaste el repositorio antes de este cambio, vuelve a clonarlo o ejecuta
  `git add --renormalize . && git checkout -- .` para que los scripts tengan finales de línea LF.
- **Mac con Apple Silicon:** la app Flutter se compila emulando x86_64, así que tarda más.
- Mira los registros de un servicio con `docker compose logs api` (o `panel`, `app`, `db`).

La app móvil nativa (Android/iOS) no corre en Docker: se compila con Flutter, ver
[app/README.md](app/README.md).

### Desarrollo sin Docker para el código

```bash
docker compose up db                       # solo la base de datos
cd backend && ./mvnw spring-boot:run       # API en :8080
cd web && npm install && npx ng serve      # panel en :4200
cd app && flutter run -d chrome            # app
```

Tests del backend (levantan PostGIS con Testcontainers):

```bash
cd backend && ./mvnw verify
```

### Cuentas de demostración

Contraseña de todas: `demo1234` (configurable con `DEMO_PASSWORD`). Datos ficticios.

| Rol | Correo |
|---|---|
| Superadmin | admin@demo.ec |
| Admin de cooperativa | admin@yunguilla.demo, admin@surandino.demo |
| Conductor | conductor1@yunguilla.demo, conductor2@yunguilla.demo, conductor@surandino.demo |
| Pasajero | pasajero@demo.ec |

### Ejemplo rápido

```bash
# Viajes de mañana de Girón (5) a Santa Isabel (6)
curl "localhost:8080/api/publico/viajes/buscar?origenId=5&destinoId=6&fecha=$(date -d tomorrow +%F)"

# Paradas a menos de 5 km
curl "localhost:8080/api/publico/paradas/cercanas?lat=-2.90&lon=-79.00&radioKm=5"
```

## Variables de entorno del API

| Variable | Uso |
|---|---|
| `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` | Conexión JDBC a PostgreSQL con PostGIS |
| `JWT_SECRET` | Clave de firma de tokens, mínimo 32 caracteres |
| `CORS_ORIGINS` | Orígenes permitidos, separados por coma (admite comodines) |
| `DEMO_HABILITADO`, `DEMO_PASSWORD` | Crea cuentas y viajes de ejemplo al arrancar |
| `PORT` | Puerto HTTP (por defecto 8080) |
