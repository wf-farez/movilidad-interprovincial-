import 'dart:convert';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

import 'api.dart';
import 'modelos.dart';

class Sesion {
  final String token;
  final Usuario usuario;
  const Sesion(this.token, this.usuario);
}

/// Sesión actual, guardada cifrada en el dispositivo.
class SesionNotifier extends Notifier<Sesion?> {
  static const _storage = FlutterSecureStorage();
  static const _clave = 'sesion';

  @override
  Sesion? build() => null;

  Future<void> restaurar() async {
    final raw = await _storage.read(key: _clave);
    if (raw == null) return;
    final j = jsonDecode(raw) as Map<String, dynamic>;
    state = Sesion(j['token'], Usuario.fromJson(j['usuario']));
  }

  Future<void> login(String email, String password) async =>
      _guardar(await Api(null).login(email, password), email);

  Future<void> registro(String nombre, String email, String password) async =>
      _guardar(await Api(null).registro(nombre, email, password), email);

  Future<void> salir() async {
    await _storage.delete(key: _clave);
    state = null;
  }

  Future<void> _guardar((String, Usuario) r, String email) async {
    final (token, u) = r;
    await _storage.write(
      key: _clave,
      value: jsonEncode({
        'token': token,
        'usuario': {'id': u.id, 'nombre': u.nombre, 'email': u.email, 'rol': u.rol},
      }),
    );
    state = Sesion(token, u);
  }
}

final sesionProvider = NotifierProvider<SesionNotifier, Sesion?>(SesionNotifier.new);
