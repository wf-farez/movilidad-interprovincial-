import { Routes } from '@angular/router';

import { authGuard } from './core/auth.guard';
import { Layout } from './pages/layout';
import { Login } from './pages/login';

export const routes: Routes = [
  { path: 'login', component: Login },
  {
    path: '',
    component: Layout,
    canActivate: [authGuard],
    children: [
      { path: '', loadComponent: () => import('./pages/tablero').then((m) => m.Tablero) },
      { path: 'viajes', loadComponent: () => import('./pages/viajes').then((m) => m.Viajes) },
      { path: 'rutas', loadComponent: () => import('./pages/rutas').then((m) => m.Rutas) },
      { path: 'paradas', loadComponent: () => import('./pages/paradas').then((m) => m.Paradas) },
      { path: 'flota', loadComponent: () => import('./pages/flota').then((m) => m.Flota) },
      { path: 'comunicados', loadComponent: () => import('./pages/comunicados').then((m) => m.Comunicados) },
      { path: 'reportes', loadComponent: () => import('./pages/reportes').then((m) => m.Reportes) },
    ],
  },
  { path: '**', redirectTo: '' },
];
