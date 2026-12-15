import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/api.dart';
import '../../core/formato.dart';
import '../../core/modelos.dart';

final paradasProvider = FutureProvider<List<Parada>>((ref) => ref.watch(apiProvider).paradas());

typedef Consulta = ({int origen, int destino, DateTime fecha});

final resultadosProvider = FutureProvider.autoDispose.family<List<ResultadoBusqueda>, Consulta>(
    (ref, c) => ref.watch(apiProvider).buscar(c.origen, c.destino, c.fecha));

class BuscarPage extends ConsumerStatefulWidget {
  const BuscarPage({super.key});

  @override
  ConsumerState<BuscarPage> createState() => _BuscarPageState();
}

class _BuscarPageState extends ConsumerState<BuscarPage> {
  Parada? _origen;
  Parada? _destino;
  DateTime _fecha = DateTime.now();
  Consulta? _consulta;

  @override
  Widget build(BuildContext context) {
    final paradas = ref.watch(paradasProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('¿A dónde viajas?')),
      body: paradas.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) => _Error(e.toString(), onReintentar: () => ref.invalidate(paradasProvider)),
        data: (lista) => ListView(
          padding: const EdgeInsets.all(16),
          children: [
            _SelectorParada(etiqueta: 'Origen', icono: Icons.trip_origin, paradas: lista, valor: _origen,
                onCambio: (p) => setState(() => _origen = p)),
            Align(
              alignment: Alignment.centerRight,
              child: IconButton(
                tooltip: 'Intercambiar',
                icon: const Icon(Icons.swap_vert),
                onPressed: () => setState(() {
                  final o = _origen;
                  _origen = _destino;
                  _destino = o;
                }),
              ),
            ),
            _SelectorParada(etiqueta: 'Destino', icono: Icons.place, paradas: lista, valor: _destino,
                onCambio: (p) => setState(() => _destino = p)),
            const SizedBox(height: 16),
            _SelectorFecha(fecha: _fecha, onCambio: (f) => setState(() => _fecha = f)),
            const SizedBox(height: 16),
            FilledButton.icon(
              icon: const Icon(Icons.search),
              label: const Text('Buscar viajes'),
              onPressed: _origen == null || _destino == null || _origen!.id == _destino!.id
                  ? null
                  : () => setState(() => _consulta = (origen: _origen!.id, destino: _destino!.id, fecha: _fecha)),
            ),
            const SizedBox(height: 24),
            if (_consulta != null) _Resultados(consulta: _consulta!),
          ],
        ),
      ),
    );
  }
}

class _SelectorParada extends StatelessWidget {
  final String etiqueta;
  final IconData icono;
  final List<Parada> paradas;
  final Parada? valor;
  final ValueChanged<Parada?> onCambio;

  const _SelectorParada(
      {required this.etiqueta, required this.icono, required this.paradas, required this.valor, required this.onCambio});

  @override
  Widget build(BuildContext context) {
    return DropdownMenu<Parada>(
      key: ValueKey(valor?.id),
      initialSelection: valor,
      expandedInsets: EdgeInsets.zero,
      enableFilter: true,
      requestFocusOnTap: true,
      label: Text(etiqueta),
      leadingIcon: Icon(icono),
      onSelected: onCambio,
      dropdownMenuEntries: [for (final p in paradas) DropdownMenuEntry(value: p, label: p.etiqueta)],
    );
  }
}

class _SelectorFecha extends StatelessWidget {
  final DateTime fecha;
  final ValueChanged<DateTime> onCambio;
  const _SelectorFecha({required this.fecha, required this.onCambio});

  @override
  Widget build(BuildContext context) {
    final hoy = DateUtils.dateOnly(DateTime.now());
    final sel = DateUtils.dateOnly(fecha);
    return Wrap(spacing: 8, children: [
      ChoiceChip(label: const Text('Hoy'), selected: sel == hoy, onSelected: (_) => onCambio(hoy)),
      ChoiceChip(
          label: const Text('Mañana'),
          selected: sel == hoy.add(const Duration(days: 1)),
          onSelected: (_) => onCambio(hoy.add(const Duration(days: 1)))),
      ActionChip(
        avatar: const Icon(Icons.calendar_month, size: 18),
        label: Text(dia(fecha)),
        onPressed: () async {
          final f = await showDatePicker(
              context: context, initialDate: fecha, firstDate: hoy, lastDate: hoy.add(const Duration(days: 60)));
          if (f != null) onCambio(f);
        },
      ),
    ]);
  }
}

class _Resultados extends ConsumerWidget {
  final Consulta consulta;
  const _Resultados({required this.consulta});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return ref.watch(resultadosProvider(consulta)).when(
          loading: () => const Center(child: CircularProgressIndicator()),
          error: (e, _) => _Error(e.toString()),
          data: (lista) => lista.isEmpty
              ? const Padding(
                  padding: EdgeInsets.all(24),
                  child: Text('No hay viajes para ese día. Prueba con otra fecha.', textAlign: TextAlign.center))
              : Column(children: [
                  for (final r in lista)
                    Card(
                      child: ListTile(
                        onTap: () => context.push(
                            '/viaje/${r.viajeId}?subida=${consulta.origen}&bajada=${consulta.destino}'),
                        title: Text('${hora(r.salida)} → ${hora(r.llegada)}',
                            style: Theme.of(context).textTheme.titleMedium),
                        subtitle: Text([
                          r.cooperativa.nombre,
                          'Unidad ${r.unidadNumero} · ${duracion(r.llegada.difference(r.salida))}',
                          if (r.retrasoMin > 0) 'Retraso de ${r.retrasoMin} min',
                        ].join('\n')),
                        isThreeLine: true,
                        trailing: Column(
                          mainAxisAlignment: MainAxisAlignment.center,
                          crossAxisAlignment: CrossAxisAlignment.end,
                          children: [
                            Text(dinero(r.precio), style: Theme.of(context).textTheme.titleMedium),
                            Text('${r.asientosDisponibles} libres'),
                          ],
                        ),
                      ),
                    ),
                ]),
        );
  }
}

class _Error extends StatelessWidget {
  final String mensaje;
  final VoidCallback? onReintentar;
  const _Error(this.mensaje, {this.onReintentar});

  @override
  Widget build(BuildContext context) => Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(mainAxisSize: MainAxisSize.min, children: [
            Text(mensaje, textAlign: TextAlign.center),
            if (onReintentar != null) TextButton(onPressed: onReintentar, child: const Text('Reintentar')),
          ]),
        ),
      );
}
