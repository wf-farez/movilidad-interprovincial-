import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { CONFIG } from './config';
import { Usuario } from './modelos';

interface Sesion { token: string; usuario: Usuario; }

const CLAVE = 'movilidad.sesion';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly sesion = signal<Sesion | null>(this.leer());

  readonly usuario = computed(() => this.sesion()?.usuario ?? null);
  readonly token = computed(() => this.sesion()?.token ?? null);
  readonly esSuperadmin = computed(() => this.usuario()?.rol === 'SUPERADMIN');

  /** Cooperativa con la que trabaja el superadmin (el admin de cooperativa siempre usa la suya). */
  readonly cooperativaElegida = signal<number | null>(null);

  async login(email: string, password: string): Promise<void> {
    const s = await firstValueFrom(
      this.http.post<Sesion>(`${CONFIG.apiUrl}/api/auth/login`, { email, password }),
    );
    if (s.usuario.rol !== 'ADMIN_COOPERATIVA' && s.usuario.rol !== 'SUPERADMIN') {
      throw new Error('Este panel es solo para administradores de cooperativas');
    }
    localStorage.setItem(CLAVE, JSON.stringify(s));
    this.sesion.set(s);
  }

  salir(): void {
    localStorage.removeItem(CLAVE);
    this.sesion.set(null);
  }

  private leer(): Sesion | null {
    try {
      const raw = localStorage.getItem(CLAVE);
      if (!raw) return null;
      const s = JSON.parse(raw) as Sesion;
      const payload = JSON.parse(atob(s.token.split('.')[1]));
      return payload.exp * 1000 > Date.now() ? s : null;
    } catch {
      return null;
    }
  }
}
