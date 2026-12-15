import { Component, inject, resource, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { ApiService } from '../core/api.service';
import { mensajeError } from '../core/auth.interceptor';
import { PasajeroManifiesto, Viaje } from '../core/modelos';
import { hora, hoyEcuador } from '../core/util';

@Component({
  selector: 'app-viajes',
  imports: [FormsModule],
  template: `
    <h1>Viajes</h1>

    <details class="tarjeta" [open]="abierto()">
      <summary><h2>Programar salidas</h2></summary>
      <form class="campos" (ngSubmit)="programar()">
        <label>Ruta
          <select name="ruta" [(ngModel)]="prog.rutaId" required>
            @for (r of rutas.value() ?? []; track r.id) { <option [ngValue]="r.id">{{ r.codigo }} · {{ r.nombre }}</option> }
          </select>
        </label>
        <label>Unidad
          <select name="unidad" [(ngModel)]="prog.unidadId" required>
            @for (u of unidades.value() ?? []; track u.id) {
              <option [ngValue]="u.id" [disabled]="u.estado !== 'ACTIVA'">{{ u.numero }} · {{ u.placa }}</option>
            }
          </select>
        </label>
        <label>Conductor
          <select name="conductor" [(ngModel)]="prog.conductorId">
            <option [ngValue]="null">Sin asignar</option>
            @for (c of conductores.value() ?? []; track c.id) { <option [ngValue]="c.id">{{ c.nombre }}</option> }
          </select>
        </label>
        <label>Desde <input type="date" name="desde" [(ngModel)]="prog.desde" required /></label>
        <label>Hasta <input type="date" name="hasta" [(ngModel)]="prog.hasta" required /></label>
        <label>Horas (separadas por coma) <input name="horas" [(ngModel)]="horas" placeholder="06:00, 09:30, 14:00" required /></label>
        <button type="submit">Programar</button>
      </form>
      @if (aviso()) { <p [class.error]="avisoError()">{{ aviso() }}</p> }
    </details>

    <div class="fila barra">
      <label>Fecha <input type="date" [ngModel]="fecha()" (ngModelChange)="fecha.set($event)" /></label>
    </div>

    <table class="tarjeta">
      <thead><tr><th>Salida</th><th>Ruta</th><th>Unidad</th><th>Estado</th><th>Retraso</th><th></th></tr></thead>
      <tbody>
        @for (v of viajes.value() ?? []; track v.id) {
          <tr>
            <td>{{ hora(v.salida) }}</td>
            <td>{{ v.ruta }}</td>
            <td>{{ v.unidad.numero }} · {{ v.unidad.placa }}</td>
            <td><span class="etiqueta" [class]="v.estado">{{ v.estado }}</span></td>
            <td>{{ v.retrasoMin ? v.retrasoMin + ' min' : '–' }}</td>
            <td class="acciones">
              <button class="secundario" (click)="verPasajeros(v)">Pasajeros</button>
              @if (v.estado === 'PROGRAMADO' || v.estado === 'EN_CURSO') {
                <button class="secundario" (click)="anunciarRetraso(v)">Retraso</button>
                <button class="peligro" (click)="cancelar(v)">Cancelar</button>
              }
            </td>
          </tr>
          @if (manifiesto()?.viajeId === v.id) {
            <tr><td colspan="6">
              @for (p of manifiesto()!.pasajeros; track p.asiento) {
                <div>Asiento {{ p.asiento }} · {{ p.pasajero }} · {{ p.subida }} → {{ p.bajada }} · {{ p.estado }}</div>
              } @empty { <span class="vacio">Sin boletos vendidos.</span> }
            </td></tr>
          }
        } @empty {
          <tr><td colspan="6" class="vacio">{{ viajes.isLoading() ? 'Cargando…' : 'No hay viajes ese día.' }}</td></tr>
        }
      </tbody>
    </table>
  `,
  styles: `
    details summary { cursor: pointer; list-style: none; }
    details summary h2 { display: inline; }
    details form { margin-top: 12px; }
    .barra { margin: 16px 0; }
    .acciones { display: flex; gap: 6px; justify-content: flex-end; }
    .acciones button { padding: 4px 10px; }
  `,
})
export class Viajes {
  private readonly api = inject(ApiService);
  protected readonly hora = hora;

  readonly fecha = signal(hoyEcuador());
  readonly viajes = resource({ params: () => this.fecha(), loader: ({ params }) => this.api.viajes(params) });
  readonly rutas = resource({ loader: () => this.api.rutas() });
  readonly unidades = resource({ loader: () => this.api.unidades() });
  readonly conductores = resource({ loader: () => this.api.conductores() });

  readonly manifiesto = signal<{ viajeId: number; pasajeros: PasajeroManifiesto[] } | null>(null);
  readonly aviso = signal<string | null>(null);
  readonly avisoError = signal(false);
  readonly abierto = signal(false);

  prog = { rutaId: null as number | null, unidadId: null as number | null, conductorId: null as number | null,
    desde: hoyEcuador(1), hasta: hoyEcuador(7) };
  horas = '06:00, 12:00, 18:00';

  async programar() {
    const horas = this.horas.split(',').map((h) => h.trim()).filter(Boolean)
      .map((h) => (h.length === 4 ? '0' + h : h));
    if (!this.prog.rutaId || !this.prog.unidadId || horas.some((h) => !/^\d{2}:\d{2}$/.test(h))) {
      this.mostrar('Revisa ruta, unidad y horas (formato 06:30)', true);
      return;
    }
    try {
      const creados = await this.api.programar({ ...this.prog, rutaId: this.prog.rutaId, unidadId: this.prog.unidadId, horas });
      this.mostrar(`${creados.length} viajes programados`, false);
      this.viajes.reload();
    } catch (e) {
      this.mostrar(mensajeError(e), true);
    }
  }

  async verPasajeros(v: Viaje) {
    if (this.manifiesto()?.viajeId === v.id) return this.manifiesto.set(null);
    this.manifiesto.set({ viajeId: v.id, pasajeros: await this.api.pasajeros(v.id) });
  }

  async anunciarRetraso(v: Viaje) {
    const r = prompt(`Minutos de retraso para la salida de las ${hora(v.salida)}`, String(v.retrasoMin || 10));
    if (r == null) return;
    await this.ejecutar(() => this.api.retraso(v.id, Number(r)));
  }

  async cancelar(v: Viaje) {
    if (!confirm(`¿Cancelar el viaje de las ${hora(v.salida)}? Los pasajeros verán el aviso en la app.`)) return;
    await this.ejecutar(() => this.api.cancelarViaje(v.id));
  }

  private async ejecutar(f: () => Promise<unknown>) {
    try {
      await f();
      this.viajes.reload();
    } catch (e) {
      alert(mensajeError(e));
    }
  }

  private mostrar(m: string, error: boolean) {
    this.aviso.set(m);
    this.avisoError.set(error);
  }
}
