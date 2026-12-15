import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:intl/date_symbol_data_local.dart';
import 'package:material_ui/material_ui.dart';

import 'core/auth.dart';
import 'features/auth/login_page.dart';
import 'features/boletos/mis_boletos_page.dart';
import 'features/buscar/buscar_page.dart';
import 'features/conductor/conductor_page.dart';
import 'features/conductor/escanear_page.dart';
import 'features/seguimiento/seguimiento_page.dart';
import 'features/viaje/viaje_page.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await initializeDateFormatting('es');
  final contenedor = ProviderContainer();
  await contenedor.read(sesionProvider.notifier).restaurar();
  runApp(UncontrolledProviderScope(container: contenedor, child: const MovilidadApp()));
}

final _router = GoRouter(routes: [
  StatefulShellRoute.indexedStack(
    builder: (context, state, shell) => _Inicio(shell: shell),
    branches: [
      StatefulShellBranch(routes: [GoRoute(path: '/', builder: (_, _) => const BuscarPage())]),
      StatefulShellBranch(routes: [GoRoute(path: '/boletos', builder: (_, _) => const MisBoletosPage())]),
      StatefulShellBranch(routes: [GoRoute(path: '/cuenta', builder: (_, _) => const _CuentaPage())]),
    ],
  ),
  GoRoute(
    path: '/viaje/:id',
    builder: (_, s) => ViajePage(
      viajeId: int.parse(s.pathParameters['id']!),
      subidaId: int.parse(s.uri.queryParameters['subida']!),
      bajadaId: int.parse(s.uri.queryParameters['bajada']!),
    ),
  ),
  GoRoute(path: '/seguimiento/:id', builder: (_, s) => SeguimientoPage(viajeId: int.parse(s.pathParameters['id']!))),
  GoRoute(path: '/login', builder: (_, _) => const LoginPage()),
  GoRoute(path: '/conductor', builder: (_, _) => const ConductorPage()),
  GoRoute(path: '/conductor/escanear', builder: (_, _) => const EscanearPage()),
]);

class MovilidadApp extends StatelessWidget {
  const MovilidadApp({super.key});

  @override
  Widget build(BuildContext context) {
    final semilla = const Color(0xFF1B7F5C);
    return MaterialApp.router(
      title: 'Movilidad interprovincial',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(colorSchemeSeed: semilla),
      darkTheme: ThemeData(colorSchemeSeed: semilla, brightness: Brightness.dark),
      routerConfig: _router,
    );
  }
}

class _Inicio extends StatelessWidget {
  final StatefulNavigationShell shell;
  const _Inicio({required this.shell});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: shell,
      bottomNavigationBar: NavigationBar(
        selectedIndex: shell.currentIndex,
        onDestinationSelected: shell.goBranch,
        destinations: const [
          NavigationDestination(icon: Icon(Icons.search), label: 'Buscar'),
          NavigationDestination(icon: Icon(Icons.confirmation_number_outlined), label: 'Mis boletos'),
          NavigationDestination(icon: Icon(Icons.person_outline), label: 'Cuenta'),
        ],
      ),
    );
  }
}

class _CuentaPage extends ConsumerWidget {
  const _CuentaPage();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final sesion = ref.watch(sesionProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('Cuenta')),
      body: sesion == null
          ? Center(child: FilledButton(onPressed: () => context.push('/login'), child: const Text('Inicia sesión')))
          : ListView(children: [
              ListTile(
                leading: const CircleAvatar(child: Icon(Icons.person)),
                title: Text(sesion.usuario.nombre),
                subtitle: Text(sesion.usuario.email),
              ),
              if (sesion.usuario.esConductor)
                ListTile(
                  leading: const Icon(Icons.directions_bus),
                  title: const Text('Modo conductor'),
                  onTap: () => context.push('/conductor'),
                ),
              ListTile(
                leading: const Icon(Icons.logout),
                title: const Text('Cerrar sesión'),
                onTap: () => ref.read(sesionProvider.notifier).salir(),
              ),
              const AboutListTile(
                applicationName: 'Movilidad interprovincial',
                aboutBoxChildren: [Text('Mapas © colaboradores de OpenStreetMap · OpenFreeMap')],
              ),
            ]),
    );
  }
}
