import { Component, inject, resource, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { ApiService, UnidadForm } from '../core/api.service';
import { mensajeError } from '../core/auth.interceptor';
import { EstadoUnidad, Unidad } from '../core/modelos';

@Component({
  selector: 'app-flota',
  imports: [FormsModule],
  template: `
    <h1>Flota y conductores</h1>
    <div class="grid-2">
      <section>
        <h2>Unidades</h2>
        <form class="tarjeta campos" (ngSubmit)="crearUnidad()">
          <label>Número <input type="number" name="numero" [(ngModel)]="unidad.numero" required min="1" /></label>
          <label>Placa <input name="placa" [(ngModel)]="unidad.placa" required placeholder="ABC-1234" /></label>
          <label>Asientos <input type="number" name="capacidad" [(ngModel)]="unidad.capacidad" required min="1" max="80" /></label>
          <button type="submit">Añadir unidad</button>
        </form>
        <table class="tarjeta">
          <thead><tr><th>N.º</th><th>Placa</th><th>Asientos</th><th>Estado</th></tr></thead>
          <tbody>
            @for (u of unidades.value() ?? []; track u.id) {
              <tr>
                <td>{{ u.numero }}</td><td>{{ u.placa }}</td><td>{{ u.capacidad }}</td>
                <td>
                  <select [ngModel]="u.estado" (ngModelChange)="cambiarEstado(u, $event)">
                    <option value="ACTIVA">Activa</option><option value="MANTENIMIENTO">Mantenimiento</option>
                    <option value="INACTIVA">Inactiva</option>
                  </select>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </section>

      <section>
        <h2>Conductores</h2>
        <form class="tarjeta campos" (ngSubmit)="crearConductor()">
          <label>Nombre <input name="nombre" [(ngModel)]="conductor.nombre" required /></label>
          <label>Correo <input type="email" name="email" [(ngModel)]="conductor.email" required /></label>
          <label>Teléfono <input name="telefono" [(ngModel)]="conductor.telefono" /></label>
          <label>Contraseña inicial <input type="password" name="password" [(ngModel)]="conductor.password" required minlength="8" /></label>
          <button type="submit">Añadir conductor</button>
        </form>
        <table class="tarjeta">
          <thead><tr><th>Nombre</th><th>Correo</th><th>Teléfono</th></tr></thead>
          <tbody>
            @for (c of conductores.value() ?? []; track c.id) {
              <tr><td>{{ c.nombre }}</td><td>{{ c.email }}</td><td>{{ c.telefono }}</td></tr>
            }
          </tbody>
        </table>
      </section>
    </div>
    @if (aviso()) { <p [class.error]="avisoError()">{{ aviso() }}</p> }
  `,
  styles: `section { display: flex; flex-direction: column; gap: 12px; min-width: 0; } h2 { margin: 0; }`,
})
export class Flota {
  private readonly api = inject(ApiService);
  readonly unidades = resource({ loader: () => this.api.unidades() });
  readonly conductores = resource({ loader: () => this.api.conductores() });
  readonly aviso = signal<string | null>(null);
  readonly avisoError = signal(false);

  unidad: UnidadForm = { numero: 1, placa: '', capacidad: 40 };
  conductor = { nombre: '', email: '', telefono: '', password: '' };

  crearUnidad() {
    return this.ejecutar(async () => {
      await this.api.crearUnidad(this.unidad);
      this.unidad = { numero: this.unidad.numero + 1, placa: '', capacidad: this.unidad.capacidad };
      this.unidades.reload();
    }, 'Unidad añadida');
  }

  cambiarEstado(u: Unidad, estado: EstadoUnidad) {
    return this.ejecutar(async () => {
      await this.api.editarUnidad(u.id, { numero: u.numero, placa: u.placa, capacidad: u.capacidad, estado });
      this.unidades.reload();
    }, `Unidad ${u.numero}: ${estado.toLowerCase()}`);
  }

  crearConductor() {
    return this.ejecutar(async () => {
      await this.api.crearConductor(this.conductor);
      this.conductor = { nombre: '', email: '', telefono: '', password: '' };
      this.conductores.reload();
    }, 'Conductor añadido. Ya puede entrar en la app con su correo.');
  }

  private async ejecutar(f: () => Promise<void>, ok: string) {
    try {
      await f();
      this.aviso.set(ok);
      this.avisoError.set(false);
    } catch (e) {
      this.aviso.set(mensajeError(e));
      this.avisoError.set(true);
    }
  }
}
