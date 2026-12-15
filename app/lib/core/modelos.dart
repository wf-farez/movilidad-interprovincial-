// Modelos que reflejan los DTO del API. Fechas en UTC desde el servidor; se muestran en hora local.

class LatLon {
  final double lat;
  final double lon;
  const LatLon(this.lat, this.lon);

  static LatLon? fromJson(Object? j) {
    if (j is! Map) return null;
    return LatLon((j['lat'] as num).toDouble(), (j['lon'] as num).toDouble());
  }
}

DateTime _fecha(Object? v) => DateTime.parse(v as String).toLocal();
double _num(Object? v) => (v as num).toDouble();

class Cooperativa {
  final int id;
  final String nombre;
  final String? colorHex;
  Cooperativa.fromJson(Map<String, dynamic> j)
      : id = j['id'],
        nombre = j['nombre'],
        colorHex = j['colorHex'];
}

class Parada {
  final int id;
  final String nombre;
  final String ciudad;
  final String tipo;
  final LatLon ubicacion;
  Parada.fromJson(Map<String, dynamic> j)
      : id = j['id'],
        nombre = j['nombre'],
        ciudad = j['ciudad'],
        tipo = j['tipo'],
        ubicacion = LatLon.fromJson(j['ubicacion'])!;

  String get etiqueta => nombre.contains(ciudad) ? nombre : '$nombre ($ciudad)';
}

class ParadaEnRuta {
  final int orden;
  final Parada parada;
  final int minutosDesdeOrigen;
  final double tarifaDesdeOrigen;
  ParadaEnRuta.fromJson(Map<String, dynamic> j)
      : orden = j['orden'],
        parada = Parada.fromJson(j['parada']),
        minutosDesdeOrigen = j['minutosDesdeOrigen'],
        tarifaDesdeOrigen = _num(j['tarifaDesdeOrigen']);
}

class RutaDetalle {
  final int id;
  final String nombre;
  final Cooperativa cooperativa;
  final List<ParadaEnRuta> paradas;
  final List<LatLon> trazado;
  RutaDetalle.fromJson(Map<String, dynamic> j)
      : id = j['id'],
        nombre = j['nombre'],
        cooperativa = Cooperativa.fromJson(j['cooperativa']),
        paradas = [for (final p in j['paradas'] as List) ParadaEnRuta.fromJson(p)],
        trazado = [for (final c in j['trazado'] as List) LatLon(_num(c[0]), _num(c[1]))];
}

class ResultadoBusqueda {
  final int viajeId;
  final Cooperativa cooperativa;
  final int rutaId;
  final String ruta;
  final int unidadNumero;
  final DateTime salida;
  final DateTime llegada;
  final int retrasoMin;
  final double precio;
  final int asientosDisponibles;
  final String estado;
  ResultadoBusqueda.fromJson(Map<String, dynamic> j)
      : viajeId = j['viajeId'],
        cooperativa = Cooperativa.fromJson(j['cooperativa']),
        rutaId = j['rutaId'],
        ruta = j['ruta'],
        unidadNumero = j['unidadNumero'],
        salida = _fecha(j['salida']),
        llegada = _fecha(j['llegada']),
        retrasoMin = j['retrasoMin'],
        precio = _num(j['precio']),
        asientosDisponibles = j['asientosDisponibles'],
        estado = j['estado'];
}

class Viaje {
  final int id;
  final int rutaId;
  final String ruta;
  final Cooperativa cooperativa;
  final int unidadNumero;
  final String placa;
  final DateTime salida;
  final String estado;
  final int retrasoMin;
  final LatLon? ultimaPosicion;
  Viaje.fromJson(Map<String, dynamic> j)
      : id = j['id'],
        rutaId = j['rutaId'],
        ruta = j['ruta'],
        cooperativa = Cooperativa.fromJson(j['cooperativa']),
        unidadNumero = j['unidad']['numero'],
        placa = j['unidad']['placa'],
        salida = _fecha(j['salida']),
        estado = j['estado'],
        retrasoMin = j['retrasoMin'],
        ultimaPosicion = LatLon.fromJson(j['ultimaPosicion']);
}

class Asientos {
  final int capacidad;
  final Set<int> ocupados;
  Asientos.fromJson(Map<String, dynamic> j)
      : capacidad = j['capacidad'],
        ocupados = {for (final a in j['ocupados'] as List) a as int};
}

class Boleto {
  final int id;
  final String codigo;
  final int viajeId;
  final String ruta;
  final DateTime salidaViaje;
  final int asiento;
  final String subida;
  final String bajada;
  final double precio;
  final String estado;
  Boleto.fromJson(Map<String, dynamic> j)
      : id = j['id'],
        codigo = j['codigo'],
        viajeId = j['viajeId'],
        ruta = j['ruta'],
        salidaViaje = _fecha(j['salidaViaje']),
        asiento = j['asiento'],
        subida = j['subida'],
        bajada = j['bajada'],
        precio = _num(j['precio']),
        estado = j['estado'];
}

class EtaParada {
  final int paradaId;
  final String nombre;
  final DateTime llegadaEstimada;
  EtaParada.fromJson(Map<String, dynamic> j)
      : paradaId = j['paradaId'],
        nombre = j['nombre'],
        llegadaEstimada = _fecha(j['llegadaEstimada']);
}

/// Mensaje en vivo de /topic/viajes/{id}.
class EventoViaje {
  final String tipo;
  final String estado;
  final int retrasoMin;
  final LatLon? posicion;
  final double? velocidadKmh;
  final List<EtaParada> proximasParadas;
  EventoViaje.fromJson(Map<String, dynamic> j)
      : tipo = j['tipo'],
        estado = j['estado'],
        retrasoMin = j['retrasoMin'],
        posicion = LatLon.fromJson(j['posicion']),
        velocidadKmh = (j['velocidadKmh'] as num?)?.toDouble(),
        proximasParadas = [for (final e in (j['proximasParadas'] as List? ?? [])) EtaParada.fromJson(e)];
}

class Usuario {
  final int id;
  final String nombre;
  final String email;
  final String rol;
  Usuario.fromJson(Map<String, dynamic> j)
      : id = j['id'],
        nombre = j['nombre'],
        email = j['email'],
        rol = j['rol'];

  bool get esConductor => rol == 'CONDUCTOR';
}
