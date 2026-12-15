import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';
import 'package:mobile_scanner/mobile_scanner.dart';

import '../../core/api.dart';

/// Escanea el QR del boleto y lo marca como usado.
class EscanearPage extends ConsumerStatefulWidget {
  const EscanearPage({super.key});

  @override
  ConsumerState<EscanearPage> createState() => _EscanearPageState();
}

class _EscanearPageState extends ConsumerState<EscanearPage> {
  bool _procesando = false;
  String? _resultado;
  bool _ok = false;

  Future<void> _detectar(BarcodeCapture captura) async {
    final codigo = captura.barcodes.firstOrNull?.rawValue;
    if (codigo == null || _procesando) return;
    setState(() => _procesando = true);
    try {
      final b = await ref.read(apiProvider).validarAbordaje(codigo);
      setState(() {
        _ok = true;
        _resultado = 'Asiento ${b.asiento} · ${b.subida} → ${b.bajada}';
      });
    } on ApiError catch (e) {
      setState(() {
        _ok = false;
        _resultado = e.mensaje;
      });
    }
    await Future<void>.delayed(const Duration(seconds: 2));
    if (mounted) setState(() => _procesando = false);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Validar boleto')),
      body: Column(children: [
        Expanded(child: MobileScanner(onDetect: _detectar)),
        if (_resultado != null)
          Container(
            width: double.infinity,
            color: _ok ? Colors.green.shade100 : Colors.red.shade100,
            padding: const EdgeInsets.all(20),
            child: Row(children: [
              Icon(_ok ? Icons.check_circle : Icons.cancel, color: _ok ? Colors.green : Colors.red),
              const SizedBox(width: 12),
              Expanded(child: Text(_resultado!)),
            ]),
          ),
      ]),
    );
  }
}
