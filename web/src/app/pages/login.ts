import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';

import { mensajeError } from '../core/auth.interceptor';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  template: `
    <main>
      <form class="tarjeta" (ngSubmit)="entrar()">
        <h1>Panel de cooperativas</h1>
        <p class="sub">Gestiona rutas, horarios y tu flota en tiempo real.</p>
        <label>Correo <input name="email" type="email" [(ngModel)]="email" required autocomplete="username" /></label>
        <label>Contraseña <input name="password" type="password" [(ngModel)]="password" required autocomplete="current-password" /></label>
        @if (error()) { <p class="error">{{ error() }}</p> }
        <button type="submit" [disabled]="cargando()">Entrar</button>
        <p class="demo">Demo: admin&#64;yunguilla.demo o admin&#64;demo.ec · contraseña demo1234</p>
      </form>
    </main>
  `,
  styles: `
    main { min-height: 100vh; display: grid; place-items: center; padding: 16px;
           background: linear-gradient(135deg, #e3f2ec, #f7f8f7); }
    form { width: 100%; max-width: 380px; display: flex; flex-direction: column; gap: 14px; }
    .sub, .demo { color: var(--gris); margin: 0; font-size: 0.9rem; }
    .demo { font-size: 0.8rem; text-align: center; }
  `,
})
export class Login {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  email = '';
  password = '';
  readonly cargando = signal(false);
  readonly error = signal<string | null>(null);

  async entrar() {
    this.cargando.set(true);
    this.error.set(null);
    try {
      await this.auth.login(this.email.trim(), this.password);
      await this.router.navigate(['/']);
    } catch (e) {
      this.error.set(mensajeError(e));
    } finally {
      this.cargando.set(false);
    }
  }
}
