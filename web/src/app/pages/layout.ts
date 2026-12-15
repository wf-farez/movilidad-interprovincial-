import { Component, inject, resource } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, FormsModule],
  template: `
    <aside>
      <div class="marca">🚌 Movilidad</div>
      <nav>
        @for (e of enlaces; track e.ruta) {
          <a [routerLink]="e.ruta" routerLinkActive="activo" [routerLinkActiveOptions]="{ exact: e.ruta === '/' }">{{ e.texto }}</a>
        }
      </nav>
      <div class="pie">
        <strong>{{ auth.usuario()?.nombre }}</strong>
        <span>{{ auth.usuario()?.cooperativa ?? 'Superadmin' }}</span>
        @if (auth.esSuperadmin()) {
          <select [ngModel]="auth.cooperativaElegida()" (ngModelChange)="elegir($event)">
            <option [ngValue]="null" disabled>Elige cooperativa</option>
            @for (c of cooperativas.value() ?? []; track c.id) { <option [ngValue]="c.id">{{ c.nombre }}</option> }
          </select>
        }
        <button class="secundario" (click)="salir()">Cerrar sesión</button>
      </div>
    </aside>
    <main>
      @if (auth.esSuperadmin() && auth.cooperativaElegida() == null) {
        <div class="tarjeta">Elige una cooperativa en el menú para empezar.</div>
      } @else {
        <!-- Al cambiar de cooperativa se recrea la página para recargar sus datos. -->
        @for (k of [auth.cooperativaElegida()]; track k) { <router-outlet /> }
      }
    </main>
  `,
  styles: `
    :host { display: grid; grid-template-columns: 220px 1fr; min-height: 100vh; }
    aside { background: #123d2e; color: #dfeee7; display: flex; flex-direction: column; padding: 16px; gap: 20px;
            position: sticky; top: 0; height: 100vh; }
    .marca { font-weight: 700; font-size: 1.15rem; color: #fff; }
    nav { display: flex; flex-direction: column; gap: 2px; }
    nav a { color: inherit; text-decoration: none; padding: 8px 10px; border-radius: 6px; }
    nav a:hover { background: rgba(255,255,255,0.08); }
    nav a.activo { background: rgba(255,255,255,0.16); color: #fff; }
    .pie { margin-top: auto; display: flex; flex-direction: column; gap: 6px; font-size: 0.85rem; }
    main { padding: 24px; min-width: 0; }
    @media (max-width: 760px) {
      :host { grid-template-columns: 1fr; }
      aside { position: static; height: auto; }
      nav { flex-direction: row; flex-wrap: wrap; }
    }
  `,
})
export class Layout {
  protected readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  readonly enlaces = [
    { ruta: '/', texto: 'Tablero' },
    { ruta: '/viajes', texto: 'Viajes' },
    { ruta: '/rutas', texto: 'Rutas' },
    { ruta: '/paradas', texto: 'Paradas' },
    { ruta: '/flota', texto: 'Flota y conductores' },
    { ruta: '/comunicados', texto: 'Comunicados' },
    { ruta: '/reportes', texto: 'Reportes' },
  ];

  readonly cooperativas = resource({ loader: () => this.api.cooperativas() });

  elegir(id: number) {
    this.auth.cooperativaElegida.set(id);
  }

  salir() {
    this.auth.salir();
    void this.router.navigate(['/login']);
  }
}
