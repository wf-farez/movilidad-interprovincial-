# App móvil (Flutter)

Una sola app para pasajeros y conductores. El modo conductor aparece en "Cuenta" cuando
el usuario tiene ese rol.

| Pantalla | Qué hace |
|---|---|
| Buscar | Origen, destino y fecha; lista de viajes con hora, precio del tramo y asientos libres |
| Elegir asiento | Mapa de la ruta (OSM), mapa de asientos 2 + 2, compra |
| Mis boletos | Boletos con código QR, seguir el bus, cancelar, reportar y calificar |
| Sigue tu bus | Bus en vivo sobre el mapa con su estela, retraso y hora estimada a cada parada |
| Modo conductor | Iniciar y finalizar viajes, compartir GPS, validar boletos con la cámara |

Stack: Flutter 3.50, Riverpod 3, go_router, Dio, MapLibre (`maplibre_gl`) con tiles de
OpenFreeMap, STOMP sobre WebSocket, `geolocator`, `mobile_scanner`, `qr_flutter`.

## Ejecutar

```bash
flutter pub get
# Web (el API debe correr en localhost:8080)
flutter run -d chrome
# Emulador Android: localhost del PC es 10.0.2.2
flutter run --dart-define=API_URL=http://10.0.2.2:8080
```

Variables con `--dart-define`:

| Variable | Por defecto |
|---|---|
| `API_URL` | `http://localhost:8080` |
| `MAP_STYLE` | `https://tiles.openfreemap.org/styles/liberty` |

## Estructura

```
lib/
├── core/        API, sesión, tiempo real (STOMP), modelos, formatos
├── features/    una carpeta por pantalla o flujo
└── widgets/     mapa de la ruta reutilizable
```
