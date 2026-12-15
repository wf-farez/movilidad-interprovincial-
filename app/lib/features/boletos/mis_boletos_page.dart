import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';
import 'package:qr_flutter/qr_flutter.dart';

import '../../core/api.dart';
import '../../core/auth.dart';
import '../../core/formato.dart';
import '../../core/modelos.dart';

final misBoletosProvider = FutureProvider.autoDispose<List<Boleto>>((ref) => ref.watch(apiProvider).misBoletos());

class MisBoletosPage extends ConsumerWidget {
  const MisBoletosPage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    if (ref.watch(sesionProvider) == null) {
      return Scaffold(
        appBar: AppBar(title: const Text('Mis boletos')),
        body: Center(
          child: FilledButton(onPressed: () => context.push('/login'), child: const Text('Inicia sesión')),
        ),
      );
    }
    return Scaffold(
      appBar: AppBar(title: const Text('Mis boletos')),
      body: RefreshIndicator(
        onRefresh: () => ref.refresh(misBoletosProvider.future),
        child: ref.watch(misBoletosProvider).when(
              loading: () => const Center(child: CircularProgressIndicator()),
              error: (e, _) => ListView(children: [Padding(padding: const EdgeInsets.all(24), child: Text('$e'))]),
              data: (lista) => lista.isEmpty
                  ? ListView(children: const [
                      Padding(padding: EdgeInsets.all(32), child: Text('Aún no tienes boletos.', textAlign: TextAlign.center))
                    ])
                  : ListView(
                      padding: const EdgeInsets.all(12),
                      children: [for (final b in lista) _TarjetaBoleto(b)],
                    ),
            ),
      ),
    );
  }
}

class _TarjetaBoleto extends ConsumerWidget {
  final Boleto b;
  const _TarjetaBoleto(this.b);

  bool get _vigente => b.estado == 'PAGADO' || b.estado == 'RESERVADO';
  bool get _antesDeSalir => b.salidaViaje.isAfter(DateTime.now());

  Future<void> _accion(BuildContext context, WidgetRef ref, Future<void> Function() f, String ok) async {
    try {
      await f();
      ref.invalidate(misBoletosProvider);
      if (context.mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(ok)));
    } on ApiError catch (e) {
      if (context.mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.mensaje)));
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final api = ref.read(apiProvider);
    return Card(
      child: ExpansionTile(
        title: Text('${b.subida} → ${b.bajada}'),
        subtitle: Text('${dia(b.salidaViaje)} · sale ${hora(b.salidaViaje)} · asiento ${b.asiento}\n'
            '${_estado(b.estado)} · ${dinero(b.precio)}'),
        children: [
          if (_vigente)
            Padding(
              padding: const EdgeInsets.all(8),
              child: Column(children: [
                QrImageView(data: b.codigo, size: 200, backgroundColor: Colors.white),
                const Text('Muestra este código al subir'),
              ]),
            ),
          OverflowBar(alignment: MainAxisAlignment.end, children: [
            TextButton.icon(
              icon: const Icon(Icons.directions_bus),
              label: const Text('Seguir el bus'),
              onPressed: () => context.push('/seguimiento/${b.viajeId}'),
            ),
            if (_vigente && _antesDeSalir)
              TextButton(
                onPressed: () => _accion(context, ref, () => api.cancelar(b.id), 'Boleto cancelado'),
                child: const Text('Cancelar'),
              ),
            if (!_antesDeSalir)
              TextButton(
                onPressed: () async {
                  final tipo = await _elegirReporte(context);
                  if (tipo != null && context.mounted) {
                    await _accion(context, ref, () => api.reportar(b.viajeId, tipo, null), 'Reporte enviado');
                  }
                },
                child: const Text('Reportar'),
              ),
            if (b.estado == 'USADO')
              TextButton(
                onPressed: () async {
                  final estrellas = await _elegirEstrellas(context);
                  if (estrellas != null && context.mounted) {
                    await _accion(context, ref, () => api.calificar(b.id, estrellas, null), 'Gracias por calificar');
                  }
                },
                child: const Text('Calificar'),
              ),
          ]),
        ],
      ),
    );
  }

  static String _estado(String e) => switch (e) {
        'PAGADO' => 'Pagado',
        'RESERVADO' => 'Reservado',
        'USADO' => 'Usado',
        'CANCELADO' => 'Cancelado',
        _ => e,
      };

  static const _tiposReporte = {
    'RETRASO': 'Retraso',
    'CONDUCCION_PELIGROSA': 'Conducción peligrosa',
    'SOBRECUPO': 'Sobrecupo',
    'LIMPIEZA': 'Limpieza',
    'OBJETO_PERDIDO': 'Objeto perdido',
    'OTRO': 'Otro',
  };

  Future<String?> _elegirReporte(BuildContext context) => showModalBottomSheet<String>(
        context: context,
        builder: (c) => SafeArea(
          child: Column(mainAxisSize: MainAxisSize.min, children: [
            const ListTile(title: Text('¿Qué pasó?')),
            for (final e in _tiposReporte.entries)
              ListTile(title: Text(e.value), onTap: () => Navigator.pop(c, e.key)),
          ]),
        ),
      );

  Future<int?> _elegirEstrellas(BuildContext context) => showDialog<int>(
        context: context,
        builder: (c) => AlertDialog(
          title: const Text('¿Cómo estuvo el viaje?'),
          content: Row(mainAxisAlignment: MainAxisAlignment.center, children: [
            for (var i = 1; i <= 5; i++)
              IconButton(
                tooltip: '$i estrellas',
                icon: const Icon(Icons.star_border),
                onPressed: () => Navigator.pop(c, i),
              ),
          ]),
        ),
      );
}
