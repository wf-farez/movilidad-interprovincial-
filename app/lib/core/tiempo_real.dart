import 'dart:async';
import 'dart:convert';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:stomp_dart_client/stomp_dart_client.dart';

import 'config.dart';
import 'modelos.dart';

/// Eventos en vivo de un viaje (posición, horas estimadas, retrasos) por STOMP sobre WebSocket.
final eventosViajeProvider = StreamProvider.autoDispose.family<EventoViaje, int>((ref, viajeId) {
  final controller = StreamController<EventoViaje>();
  late final StompClient cliente;
  cliente = StompClient(
    config: StompConfig(
      url: Config.wsUrl,
      reconnectDelay: const Duration(seconds: 5),
      onConnect: (_) {
        cliente.subscribe(
          destination: '/topic/viajes/$viajeId',
          callback: (frame) {
            final body = frame.body;
            if (body != null) controller.add(EventoViaje.fromJson(jsonDecode(body)));
          },
        );
      },
      onWebSocketError: (e) => controller.addError('Sin conexión en vivo'),
    ),
  );
  cliente.activate();
  ref.onDispose(() {
    cliente.deactivate();
    controller.close();
  });
  return controller.stream;
});
