/// Configuración por entorno con --dart-define, por ejemplo:
///   flutter run --dart-define=API_URL=https://movilidad-api.onrender.com
/// En el emulador de Android, localhost del PC es 10.0.2.2.
class Config {
  static const apiUrl = String.fromEnvironment('API_URL', defaultValue: 'http://localhost:8080');

  /// Estilo vectorial de OpenFreeMap: datos de OpenStreetMap, sin clave ni costo.
  static const estiloMapa = String.fromEnvironment(
    'MAP_STYLE',
    defaultValue: 'https://tiles.openfreemap.org/styles/liberty',
  );

  static String get wsUrl =>
      '${apiUrl.replaceFirst(RegExp(r'^http'), 'ws')}/ws';
}
