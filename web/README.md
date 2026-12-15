# Panel web de cooperativas (Angular)

Panel para administradores de cooperativas. Usa el mismo API que la app móvil.

| Sección | Qué hace |
|---|---|
| Tablero | Cifras del día y mapa con los buses en ruta, actualizado en vivo por WebSocket |
| Viajes | Programar salidas en lote (rango de fechas y horas), anunciar retrasos, cancelar y ver pasajeros |
| Rutas | Editor de rutas sobre el mapa: paradas en orden, tiempos y tarifas, trazado por carretera con OSRM |
| Paradas | Buscar lugares en OpenStreetMap (Nominatim) o ubicarlos tocando el mapa |
| Flota y conductores | Unidades con su estado y cuentas de conductores |
| Comunicados | Avisos que los pasajeros ven en la app |
| Reportes | Incidentes reportados por pasajeros y su seguimiento |

El superadmin elige la cooperativa en el menú lateral.

Stack: Angular 22 (componentes standalone, signals, `resource`, sin zone.js), MapLibre GL JS 6
con tiles de OpenFreeMap, STOMP sobre WebSocket.

## Ejecutar

```bash
npm install
npx ng serve          # http://localhost:4200, con el API en localhost:8080
npx ng build          # salida en dist/web/browser
```

La URL del API y el estilo del mapa se configuran en `public/config.js`, que se puede
editar al desplegar sin volver a compilar.

Cuenta demo: `admin@yunguilla.demo` / `demo1234`.
