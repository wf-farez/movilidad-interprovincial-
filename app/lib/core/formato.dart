import 'package:intl/intl.dart';

final _hora = DateFormat('HH:mm');
final _dia = DateFormat("EEE d 'de' MMM", 'es');

String hora(DateTime t) => _hora.format(t);
String dia(DateTime t) => _dia.format(t);
String dinero(double v) => '\$${v.toStringAsFixed(2)}';

String duracion(Duration d) {
  final h = d.inHours;
  final m = d.inMinutes % 60;
  return h > 0 ? '$h h ${m.toString().padLeft(2, '0')} min' : '$m min';
}
