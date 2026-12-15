import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/api.dart';
import '../../core/formato.dart';
import '../../core/modelos.dart';
import '../../core/tiempo_real.dart';
import '../../widgets/mapa_ruta.dart';
import '../viaje/viaje_page.dart';

final recorridoProvider =
    FutureProvider.autoDispose.family<List<LatLon>, int>((ref, id) => ref.watch(apiProvider).recorrido(id));

/// Bus en vivo: posición, estela, retraso y hora estimada a cada parada.
class SeguimientoPage extends ConsumerStatefulWidget {
  final int viajeId;
  const SeguimientoPage({super.key, required this.viajeId});

  @override
  ConsumerState<SeguimientoPage> createState() => _SeguimientoPageState();
}

class _SeguimientoPageState extends ConsumerState<SeguimientoPage> {
  final List<LatLon> _estela = [];
  EventoViaje? _ultimo;

  @override
  Widget build(BuildContext context) {
    ref.listen(eventosViajeProvider(widget.viajeId), (_, next) {
      final e = next.value;
      if (e == null) return;
      setState(() {
        _ultimo = e;
        if (e.posicion != null) _estela.add(e.posicion!);
      });
    });
    ref.listen(recorridoProvider(widget.viajeId), (_, next) {
      final inicial = next.value;
      if (inicial != null && _estela.isEmpty) setState(() => _estela.addAll(inicial));
    });
    final datos = ref.watch(viajeProvider(widget.viajeId));
    final enVivo = ref.watch(eventosViajeProvider(widget.viajeId));
    return Scaffold(
      appBar: AppBar(title: const Text('Sigue tu bus')),
      body: datos.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) => Center(child: Text('$e')),
        data: (d) {
          final (viaje, ruta) = d;
          final estado = _ultimo?.estado ?? viaje.estado;
          final retraso = _ultimo?.retrasoMin ?? viaje.retrasoMin;
          final bus = _ultimo?.posicion ?? (_estela.isNotEmpty ? _estela.last : viaje.ultimaPosicion);
          return Column(children: [
            Expanded(
              flex: 3,
              child: MapaRuta(
                trazado: ruta.trazado,
                paradas: [for (final p in ruta.paradas) p.parada],
                bus: bus,
                estela: List.of(_estela),
                colorHex: ruta.cooperativa.colorHex,
              ),
            ),
            Expanded(
              flex: 2,
              child: ListView(children: [
                ListTile(
                  leading: Icon(enVivo.hasError ? Icons.cloud_off : Icons.sensors,
                      color: enVivo.hasError ? Colors.grey : Colors.green),
                  title: Text('${ruta.nombre} · Unidad ${viaje.unidadNumero}'),
                  subtitle: Text(switch (estado) {
                    'PROGRAMADO' => 'Sale a las ${hora(viaje.salida)}',
                    'EN_CURSO' => retraso > 2 ? 'En camino, $retraso min de retraso' : 'En camino, a tiempo',
                    'FINALIZADO' => 'El viaje terminó',
                    'CANCELADO' => 'Viaje cancelado',
                    _ => estado,
                  }),
                ),
                if (_ultimo != null)
                  for (final eta in _ultimo!.proximasParadas)
                    ListTile(
                      dense: true,
                      leading: const Icon(Icons.schedule),
                      title: Text(eta.nombre),
                      trailing: Text(hora(eta.llegadaEstimada)),
                    )
                else if (estado == 'EN_CURSO')
                  const ListTile(title: Text('Esperando la próxima posición del bus…')),
              ]),
            ),
          ]);
        },
      ),
    );
  }
}
