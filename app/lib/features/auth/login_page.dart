import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/api.dart';
import '../../core/auth.dart';

/// Inicio de sesión y registro de pasajeros. Devuelve true al cerrar si hubo sesión.
class LoginPage extends ConsumerStatefulWidget {
  const LoginPage({super.key});

  @override
  ConsumerState<LoginPage> createState() => _LoginPageState();
}

class _LoginPageState extends ConsumerState<LoginPage> {
  final _form = GlobalKey<FormState>();
  final _nombre = TextEditingController();
  final _email = TextEditingController();
  final _password = TextEditingController();
  bool _registro = false;
  bool _cargando = false;
  String? _error;

  Future<void> _enviar() async {
    if (!_form.currentState!.validate()) return;
    setState(() {
      _cargando = true;
      _error = null;
    });
    final sesion = ref.read(sesionProvider.notifier);
    try {
      _registro
          ? await sesion.registro(_nombre.text.trim(), _email.text.trim(), _password.text)
          : await sesion.login(_email.text.trim(), _password.text);
      if (mounted) context.pop(true);
    } on ApiError catch (e) {
      setState(() => _error = e.mensaje);
    } finally {
      if (mounted) setState(() => _cargando = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text(_registro ? 'Crear cuenta' : 'Iniciar sesión')),
      body: Form(
        key: _form,
        child: ListView(padding: const EdgeInsets.all(24), children: [
          if (_registro)
            TextFormField(
              controller: _nombre,
              decoration: const InputDecoration(labelText: 'Nombre'),
              textCapitalization: TextCapitalization.words,
              validator: (v) => v == null || v.trim().isEmpty ? 'Escribe tu nombre' : null,
            ),
          TextFormField(
            controller: _email,
            decoration: const InputDecoration(labelText: 'Correo'),
            keyboardType: TextInputType.emailAddress,
            autofillHints: const [AutofillHints.email],
            validator: (v) => v != null && v.contains('@') ? null : 'Correo inválido',
          ),
          TextFormField(
            controller: _password,
            decoration: const InputDecoration(labelText: 'Contraseña'),
            obscureText: true,
            autofillHints: const [AutofillHints.password],
            validator: (v) => v != null && v.length >= 8 ? null : 'Mínimo 8 caracteres',
          ),
          const SizedBox(height: 16),
          if (_error != null)
            Text(_error!, style: TextStyle(color: Theme.of(context).colorScheme.error)),
          const SizedBox(height: 8),
          FilledButton(
            onPressed: _cargando ? null : _enviar,
            child: Text(_registro ? 'Crear cuenta' : 'Entrar'),
          ),
          TextButton(
            onPressed: () => setState(() => _registro = !_registro),
            child: Text(_registro ? 'Ya tengo cuenta' : 'No tengo cuenta, registrarme'),
          ),
          const SizedBox(height: 24),
          Text('Demo: pasajero@demo.ec o conductor1@yunguilla.demo, contraseña demo1234',
              style: Theme.of(context).textTheme.bodySmall, textAlign: TextAlign.center),
        ]),
      ),
    );
  }
}
