import 'dart:math' as math;

import 'package:material_ui/material_ui.dart';
import 'package:maplibre_gl/maplibre_gl.dart';

import '../core/config.dart';
import '../core/modelos.dart';

/// Mapa de OpenStreetMap (MapLibre + OpenFreeMap) con el trazado de la ruta, sus paradas
/// y, si se conoce, la posición del bus y su estela.
class MapaRuta extends StatefulWidget {
  final List<LatLon> trazado;
  final List<Parada> paradas;
  final Set<int> paradasResaltadas;
  final LatLon? bus;
  final List<LatLon> estela;
  final String? colorHex;

  const MapaRuta({
    super.key,
    required this.trazado,
    required this.paradas,
    this.paradasResaltadas = const {},
    this.bus,
    this.estela = const [],
    this.colorHex,
  });

  @override
  State<MapaRuta> createState() => _MapaRutaState();
}

class _MapaRutaState extends State<MapaRuta> {
  MapLibreMapController? _mapa;
  bool _estiloListo = false;
  Circle? _bus;
  Line? _estela;

  String get _color => widget.colorHex ?? '#1B7F5C';

  LatLng _ll(LatLon p) => LatLng(p.lat, p.lon);

  List<LatLon> get _todos => [...widget.trazado, ...widget.paradas.map((p) => p.ubicacion)];

  LatLng get _centro {
    final pts = _todos;
    if (pts.isEmpty) return const LatLng(-2.9, -79.0); // Cuenca
    return LatLng(pts.map((p) => p.lat).reduce((a, b) => a + b) / pts.length,
        pts.map((p) => p.lon).reduce((a, b) => a + b) / pts.length);
  }

  Future<void> _dibujar() async {
    final m = _mapa;
    if (m == null || !_estiloListo) return;
    await m.clearLines();
    await m.clearCircles();
    _bus = null;
    _estela = null;

    if (widget.trazado.length >= 2) {
      await m.addLine(LineOptions(
        geometry: widget.trazado.map(_ll).toList(),
        lineColor: _color,
        lineWidth: 5,
        lineOpacity: 0.85,
      ));
    }
    for (final p in widget.paradas) {
      final resaltada = widget.paradasResaltadas.contains(p.id);
      await m.addCircle(CircleOptions(
        geometry: _ll(p.ubicacion),
        circleRadius: resaltada ? 8 : (p.tipo == 'TERMINAL' ? 6 : 4),
        circleColor: resaltada ? _color : '#FFFFFF',
        circleStrokeColor: _color,
        circleStrokeWidth: 2,
      ));
    }
    await _dibujarBus();
    _encuadrar();
  }

  Future<void> _dibujarBus() async {
    final m = _mapa;
    if (m == null || !_estiloListo) return;
    if (widget.estela.length >= 2) {
      final opts = LineOptions(geometry: widget.estela.map(_ll).toList(), lineColor: '#F28C28', lineWidth: 3);
      _estela == null ? _estela = await m.addLine(opts) : await m.updateLine(_estela!, opts);
    }
    final bus = widget.bus;
    if (bus == null) return;
    final opts = CircleOptions(
      geometry: _ll(bus),
      circleRadius: 10,
      circleColor: '#F28C28',
      circleStrokeColor: '#FFFFFF',
      circleStrokeWidth: 3,
    );
    _bus == null ? _bus = await m.addCircle(opts) : await m.updateCircle(_bus!, opts);
  }

  void _encuadrar() {
    final pts = _todos;
    if (pts.length < 2) return;
    final sw = LatLng(pts.map((p) => p.lat).reduce(math.min), pts.map((p) => p.lon).reduce(math.min));
    final ne = LatLng(pts.map((p) => p.lat).reduce(math.max), pts.map((p) => p.lon).reduce(math.max));
    _mapa?.animateCamera(CameraUpdate.newLatLngBounds(LatLngBounds(southwest: sw, northeast: ne),
        left: 40, top: 40, right: 40, bottom: 40));
  }

  @override
  void didUpdateWidget(MapaRuta old) {
    super.didUpdateWidget(old);
    if (old.trazado != widget.trazado || old.paradas != widget.paradas ||
        old.paradasResaltadas != widget.paradasResaltadas) {
      _dibujar();
    } else if (old.bus != widget.bus || old.estela != widget.estela) {
      _dibujarBus();
    }
  }

  @override
  Widget build(BuildContext context) {
    // MapLibre muestra la atribución de OpenStreetMap que exige su licencia.
    return MapLibreMap(
      styleString: Config.estiloMapa,
      initialCameraPosition: CameraPosition(target: _centro, zoom: 9),
      onMapCreated: (c) => _mapa = c,
      onStyleLoadedCallback: () {
        _estiloListo = true;
        _dibujar();
      },
    );
  }
}
