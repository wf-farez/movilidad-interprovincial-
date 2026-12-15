import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/api.dart';
import '../../core/auth.dart';
import '../../core/formato.dart';
import '../../core/modelos.dart';
import '../../widgets/mapa_ruta.dart';

final viajeProvider = FutureProvider.autoDispose.family<(Viaje, RutaDetalle), int>((ref, id) async {
  final api = ref.watch(apiProvider);
  final v = await api.viaje(id);
  return (v, await api.ruta(v.rutaId));
});

final asientosProvider =
    FutureProvider.autoDispose.family<Asientos, int>((ref, id) => ref.watch(apiProvider).asientos(id));

class ViajePage extends ConsumerStatefulWidget {
  final int viajeId;
  final int subidaId;
  final int bajadaId;
  const ViajePage({super.key, required this.viajeId, required this.subidaId, required this.bajadaId});

  @override
  ConsumerState<ViajePage> createState() => _ViajePageState();
}

class _ViajePageState extends ConsumerState<ViajePage> {
  int? _asiento;
  bool _comprando = false;

  Future<void> _comprar() async {
    if (ref.read(sesionProvider) == null) {
      final ok = await context.push<bool>('/login');
      if (ok != true || !mounted) return;
    }
    setState(() => _comprando = true);
    try {
      await ref.read(apiProvider).comprar(widget.viajeId, _asiento!, widget.subidaId, widget.bajadaId);
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('¡Boleto comprado! Lo tienes en Mis boletos.')));
      context.go('/boletos');
    } on ApiError catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.mensaje)));
      ref.invalidate(asientosProvider(widget.viajeId));
      setState(() => _asiento = null);
    } finally {
      if (mounted) setState(() => _comprando = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final datos = ref.watch(viajeProvider(widget.viajeId));
    return Scaffold(
      appBar: AppBar(title: const Text('Elige tu asiento')),
      body: datos.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) => Center(child: Text(e.toString())),
        data: (d) {
          final (viaje, ruta) = d;
          final sub = ruta.paradas.where((p) => p.parada.id == widget.subidaId).firstOrNull;
          final baj = ruta.paradas.where((p) => p.parada.id == widget.bajadaId).firstOrNull;
          if (sub == null || baj == null || sub.orden >= baj.orden) {
            return const Center(child: Text('Este viaje no pasa por esas paradas en ese orden.'));
          }
          final salida = viaje.salida.add(Duration(minutes: sub.minutosDesdeOrigen + viaje.retrasoMin));
          final llegada = viaje.salida.add(Duration(minutes: baj.minutosDesdeOrigen + viaje.retrasoMin));
          final precio = baj.tarifaDesdeOrigen - sub.tarifaDesdeOrigen;
          return Column(children: [
            SizedBox(
              height: 220,
              child: MapaRuta(
                trazado: ruta.trazado,
                paradas: [for (final p in ruta.paradas) p.parada],
                paradasResaltadas: {widget.subidaId, widget.bajadaId},
                colorHex: ruta.cooperativa.colorHex,
              ),
            ),
            ListTile(
              title: Text('${sub.parada.nombre} → ${baj.parada.nombre}'),
              subtitle: Text('${dia(salida)} · ${hora(salida)} a ${hora(llegada)}\n'
                  '${ruta.cooperativa.nombre} · Unidad ${viaje.unidadNumero}'),
              isThreeLine: true,
              trailing: Text(dinero(precio), style: Theme.of(context).textTheme.titleLarge),
            ),
            const Divider(height: 1),
            Expanded(
              child: ref.watch(asientosProvider(widget.viajeId)).when(
                    loading: () => const Center(child: CircularProgressIndicator()),
                    error: (e, _) => Center(child: Text(e.toString())),
                    data: (a) => MapaAsientos(
                      asientos: a,
                      seleccionado: _asiento,
                      onElegir: (n) => setState(() => _asiento = n),
                    ),
                  ),
            ),
            SafeArea(
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: FilledButton(
                  style: FilledButton.styleFrom(minimumSize: const Size.fromHeight(48)),
                  onPressed: _asiento == null || _comprando ? null : _comprar,
                  child: Text(_asiento == null ? 'Elige un asiento' : 'Comprar asiento $_asiento · ${dinero(precio)}'),
                ),
              ),
            ),
          ]);
        },
      ),
    );
  }
}

/// Distribución típica de bus: dos asientos, pasillo, dos asientos.
class MapaAsientos extends StatelessWidget {
  final Asientos asientos;
  final int? seleccionado;
  final ValueChanged<int> onElegir;
  const MapaAsientos({super.key, required this.asientos, required this.seleccionado, required this.onElegir});

  @override
  Widget build(BuildContext context) {
    final esquema = Theme.of(context).colorScheme;
    final filas = (asientos.capacidad / 4).ceil();
    return ListView.builder(
      padding: const EdgeInsets.symmetric(vertical: 12, horizontal: 48),
      itemCount: filas,
      itemBuilder: (_, f) => Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          for (var c = 0; c < 4; c++) ...[
            if (c == 2) const SizedBox(width: 24),
            Builder(builder: (_) {
              final n = f * 4 + c + 1;
              if (n > asientos.capacidad) return const SizedBox(width: 48, height: 48);
              final ocupado = asientos.ocupados.contains(n);
              final elegido = n == seleccionado;
              return Padding(
                padding: const EdgeInsets.all(4),
                child: Semantics(
                  label: 'Asiento $n${ocupado ? ', ocupado' : ''}',
                  button: !ocupado,
                  child: InkWell(
                    onTap: ocupado ? null : () => onElegir(n),
                    borderRadius: BorderRadius.circular(8),
                    child: Container(
                      width: 44,
                      height: 44,
                      alignment: Alignment.center,
                      decoration: BoxDecoration(
                        color: ocupado
                            ? esquema.surfaceContainerHighest
                            : elegido
                                ? esquema.primary
                                : esquema.surface,
                        border: Border.all(color: ocupado ? Colors.transparent : esquema.primary),
                        borderRadius: BorderRadius.circular(8),
                      ),
                      child: Text('$n',
                          style: TextStyle(
                              color: elegido ? esquema.onPrimary : (ocupado ? esquema.outline : esquema.primary))),
                    ),
                  ),
                ),
              );
            }),
          ],
        ],
      ),
    );
  }
}
