import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'auth.dart';
import 'config.dart';
import 'modelos.dart';

/// Error legible a partir de la respuesta RFC 9457 del API.
class ApiError implements Exception {
  final String mensaje;
  final int? status;
  ApiError(this.mensaje, [this.status]);

  factory ApiError.de(Object e) {
    if (e is DioException) {
      final data = e.response?.data;
      if (data is Map && data['detail'] is String) {
        return ApiError(data['detail'], e.response?.statusCode);
      }
      if (e.response == null) return ApiError('No hay conexión con el servidor');
    }
    return ApiError('Ocurrió un error inesperado');
  }

  @override
  String toString() => mensaje;
}

class Api {
  final Dio _dio;
  Api(String? token)
      : _dio = Dio(BaseOptions(
          baseUrl: Config.apiUrl,
          connectTimeout: const Duration(seconds: 10),
          headers: {if (token != null) 'Authorization': 'Bearer $token'},
        ));

  Future<T> _get<T>(String path, T Function(dynamic) map, [Map<String, dynamic>? q]) async {
    try {
      return map((await _dio.get(path, queryParameters: q)).data);
    } catch (e) {
      throw ApiError.de(e);
    }
  }

  Future<T> _post<T>(String path, Object? body, T Function(dynamic) map) async {
    try {
      return map((await _dio.post(path, data: body)).data);
    } catch (e) {
      throw ApiError.de(e);
    }
  }

  // Público
  Future<List<Parada>> paradas() => _get('/api/publico/paradas', (d) => [for (final p in d) Parada.fromJson(p)]);
  Future<RutaDetalle> ruta(int id) => _get('/api/publico/rutas/$id', (d) => RutaDetalle.fromJson(d));
  Future<Viaje> viaje(int id) => _get('/api/publico/viajes/$id', (d) => Viaje.fromJson(d));
  Future<Asientos> asientos(int viajeId) =>
      _get('/api/publico/viajes/$viajeId/asientos', (d) => Asientos.fromJson(d));
  Future<List<LatLon>> recorrido(int viajeId) =>
      _get('/api/publico/viajes/$viajeId/recorrido', (d) => [for (final p in d) LatLon.fromJson(p)!]);
  Future<List<ResultadoBusqueda>> buscar(int origenId, int destinoId, DateTime fecha) => _get(
        '/api/publico/viajes/buscar',
        (d) => [for (final r in d) ResultadoBusqueda.fromJson(r)],
        {
          'origenId': origenId,
          'destinoId': destinoId,
          'fecha': '${fecha.year}-${_dos(fecha.month)}-${_dos(fecha.day)}',
        },
      );

  // Sesión
  Future<(String, Usuario)> login(String email, String password) => _post(
      '/api/auth/login', {'email': email, 'password': password}, (d) => (d['token'] as String, Usuario.fromJson(d['usuario'])));
  Future<(String, Usuario)> registro(String nombre, String email, String password) => _post(
      '/api/auth/registro',
      {'nombre': nombre, 'email': email, 'password': password},
      (d) => (d['token'] as String, Usuario.fromJson(d['usuario'])));

  // Pasajero
  Future<Boleto> comprar(int viajeId, int asiento, int subidaId, int bajadaId) => _post('/api/boletos',
      {'viajeId': viajeId, 'asiento': asiento, 'subidaId': subidaId, 'bajadaId': bajadaId}, (d) => Boleto.fromJson(d));
  Future<List<Boleto>> misBoletos() => _get('/api/boletos/mios', (d) => [for (final b in d) Boleto.fromJson(b)]);
  Future<Boleto> cancelar(int boletoId) => _post('/api/boletos/$boletoId/cancelar', null, (d) => Boleto.fromJson(d));
  Future<void> calificar(int boletoId, int estrellas, String? comentario) =>
      _post('/api/boletos/$boletoId/calificacion', {'estrellas': estrellas, 'comentario': comentario}, (_) {});
  Future<void> reportar(int viajeId, String tipo, String? descripcion) =>
      _post('/api/viajes/$viajeId/reportes', {'tipo': tipo, 'descripcion': descripcion}, (_) {});

  // Conductor
  Future<List<Viaje>> viajesConductor() =>
      _get('/api/conductor/viajes', (d) => [for (final v in d) Viaje.fromJson(v)]);
  Future<Viaje> iniciar(int viajeId) =>
      _post('/api/conductor/viajes/$viajeId/iniciar', null, (d) => Viaje.fromJson(d));
  Future<Viaje> finalizar(int viajeId) =>
      _post('/api/conductor/viajes/$viajeId/finalizar', null, (d) => Viaje.fromJson(d));
  Future<EventoViaje> enviarPosicion(int viajeId, double lat, double lon, double? velocidadKmh) => _post(
      '/api/conductor/viajes/$viajeId/posicion',
      {'lat': lat, 'lon': lon, 'velocidadKmh': velocidadKmh},
      (d) => EventoViaje.fromJson(d));
  Future<Boleto> validarAbordaje(String codigo) =>
      _post('/api/conductor/abordaje', {'codigo': codigo}, (d) => Boleto.fromJson(d));

  static String _dos(int n) => n.toString().padLeft(2, '0');
}

final apiProvider = Provider<Api>((ref) => Api(ref.watch(sesionProvider)?.token));
