import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:geolocator/geolocator.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/api.dart';
import '../../core/formato.dart';
import '../../core/modelos.dart';

final viajesConductorProvider =
    FutureProvider.autoDispose<List<Viaje>>((ref) => ref.watch(apiProvider).viajesConductor());

/// Modo conductor: iniciar el viaje, compartir el GPS y validar boletos.
class ConductorPage extends ConsumerStatefulWidget {
  const ConductorPage({super.key});

  @override
  ConsumerState<ConductorPage> createState() => _ConductorPageState();
}

class _ConductorPageState extends ConsumerState<ConductorPage> {
  StreamSubscription<Position>? _gps;
  int? _viajeEnVivo;
  EventoViaje? _ultimo;
  String? _aviso;

  @override
  void dispose() {
    _gps?.cancel();
    super.dispose();
  }

  void _mostrar(String m) => ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(m)));

  Future<bool> _permisoUbicacion() async {
    if (!await Geolocator.isLocationServiceEnabled()) {
      _mostrar('Activa la ubicación del teléfono');
      return false;
    }
    var p = await Geolocator.checkPermission();
    if (p == LocationPermission.denied) p = await Geolocator.requestPermission();
    if (p == LocationPermission.denied || p == LocationPermission.deniedForever) {
      _mostrar('Sin permiso de ubicación no se puede compartir el bus');
      return false;
    }
    return true;
  }

  Future<void> _compartir(Viaje v) async {
    if (!await _permisoUbicacion()) return;
    await _gps?.cancel();
    final api = ref.read(apiProvider);
    // Un punto cada 30 m o al menos cuando el sistema lo entregue: suficiente para una ruta interprovincial.
    _gps = Geolocator.getPositionStream(
      locationSettings: const LocationSettings(accuracy: LocationAccuracy.high, distanceFilter: 30),
    ).listen((pos) async {
      try {
        final e = await api.enviarPosicion(v.id, pos.latitude, pos.longitude, pos.speed * 3.6);
        if (mounted) {
          setState(() {
            _ultimo = e;
            _aviso = null;
          });
        }
      } on ApiError catch (e) {
        if (mounted) setState(() => _aviso = e.mensaje);
      }
    });
    setState(() => _viajeEnVivo = v.id);
  }

  Future<void> _ejecutar(Future<Object?> Function() f) async {
    try {
      await f();
      ref.invalidate(viajesConductorProvider);
    } on ApiError catch (e) {
      _mostrar(e.mensaje);
    }
  }

  @override
  Widget build(BuildContext context) {
    final api = ref.read(apiProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('Mis viajes')),
      floatingActionButton: FloatingActionButton.extended(
        icon: const Icon(Icons.qr_code_scanner),
        label: const Text('Validar boleto'),
        onPressed: () => context.push('/conductor/escanear'),
      ),
      body: RefreshIndicator(
        onRefresh: () => ref.refresh(viajesConductorProvider.future),
        child: ref.watch(viajesConductorProvider).when(
              loading: () => const Center(child: CircularProgressIndicator()),
              error: (e, _) => ListView(children: [Padding(padding: const EdgeInsets.all(24), child: Text('$e'))]),
              data: (viajes) => ListView(padding: const EdgeInsets.fromLTRB(12, 12, 12, 96), children: [
                if (viajes.isEmpty) const ListTile(title: Text('No tienes viajes asignados hoy ni mañana.')),
                for (final v in viajes)
                  Card(
                    child: Padding(
                      padding: const EdgeInsets.all(12),
                      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                        Text('${hora(v.salida)} · ${v.ruta}', style: Theme.of(context).textTheme.titleMedium),
                        Text('${dia(v.salida)} · Unidad ${v.unidadNumero} (${v.placa}) · ${v.estado}'),
                        if (_viajeEnVivo == v.id) ...[
                          const SizedBox(height: 8),
                          Text(_aviso ??
                              (_ultimo == null
                                  ? 'Compartiendo ubicación…'
                                  : 'Retraso: ${_ultimo!.retrasoMin} min · Próxima: '
                                      '${_ultimo!.proximasParadas.isEmpty ? 'llegada' : '${_ultimo!.proximasParadas.first.nombre} ${hora(_ultimo!.proximasParadas.first.llegadaEstimada)}'}')),
                        ],
                        OverflowBar(alignment: MainAxisAlignment.end, children: [
                          if (v.estado == 'PROGRAMADO')
                            FilledButton(
                              onPressed: () => _ejecutar(() async {
                                await api.iniciar(v.id);
                                await _compartir(v);
                                return null;
                              }),
                              child: const Text('Iniciar viaje'),
                            ),
                          if (v.estado == 'EN_CURSO' && _viajeEnVivo != v.id)
                            OutlinedButton(onPressed: () => _compartir(v), child: const Text('Compartir ubicación')),
                          if (v.estado == 'EN_CURSO')
                            FilledButton.tonal(
                              onPressed: () => _ejecutar(() async {
                                await _gps?.cancel();
                                setState(() => _viajeEnVivo = null);
                                return api.finalizar(v.id);
                              }),
                              child: const Text('Finalizar'),
                            ),
                        ]),
                      ]),
                    ),
                  ),
              ]),
            ),
      ),
    );
  }
}
