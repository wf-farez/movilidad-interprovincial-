import { Component, computed, inject, resource, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { ApiService, ParadaForm } from '../core/api.service';
import { mensajeError } from '../core/auth.interceptor';
import { Parada } from '../core/modelos';
import { LugarOsm, buscarLugar } from '../core/osm';
import { Mapa, PuntoMapa } from '../shared/mapa';

const VACIA: ParadaForm = { nombre: '', ciudad: '', provincia: '', tipo: 'PARADA', lat: 0, lon: 0, osmId: null };

@Component({
  selector: 'app-paradas',
  imports: [FormsModule, Mapa],
  template: `
    <h1>Paradas y terminales</h1>
    <p class="ayuda">Las paradas son compartidas por todas las cooperativas. Busca el lugar en OpenStreetMap o toca el mapa.</p>
    <div class="grid-2">
      <div class="tarjeta mapa">
        <app-mapa [puntos]="puntos()" [encuadrar]="primeraCarga()" (clicMapa)="ubicar($event)" (clicPunto)="editarPorId($event)" />
      </div>
      <div class="lado">
        <form class="tarjeta buscar" (ngSubmit)="buscar()">
          <input name="q" [(ngModel)]="q" placeholder="Buscar en OpenStreetMap, p. ej. Terminal Terrestre Loja" />
          <button type="submit">Buscar</button>
        </form>
        @for (l of lugares(); track l.osmId) {
          <button class="secundario lugar" (click)="usarLugar(l)">{{ l.nombre }} · {{ l.ciudad }}, {{ l.provincia }}</button>
        }

        <form class="tarjeta campos" (ngSubmit)="guardar()">
          <label>Nombre <input name="nombre" [(ngModel)]="form.nombre" required /></label>
          <label>Ciudad <input name="ciudad" [(ngModel)]="form.ciudad" required /></label>
          <label>Provincia <input name="provincia" [(ngModel)]="form.provincia" required /></label>
          <label>Tipo
            <select name="tipo" [(ngModel)]="form.tipo"><option value="PARADA">Parada</option><option value="TERMINAL">Terminal</option></select>
          </label>
          <label>Latitud <input type="number" step="any" name="lat" [(ngModel)]="form.lat" required /></label>
          <label>Longitud <input type="number" step="any" name="lon" [(ngModel)]="form.lon" required /></label>
          <button type="submit">{{ editando() ? 'Guardar cambios' : 'Crear parada' }}</button>
          @if (editando()) { <button type="button" class="secundario" (click)="limpiar()">Nueva</button> }
        </form>
        @if (aviso()) { <p [class.error]="avisoError()">{{ aviso() }}</p> }

        <table class="tarjeta">
          <thead><tr><th>Parada</th><th>Ciudad</th><th>Tipo</th></tr></thead>
          <tbody>
            @for (p of paradas.value() ?? []; track p.id) {
              <tr (click)="editar(p)" class="clic"><td>{{ p.nombre }}</td><td>{{ p.ciudad }}</td><td>{{ p.tipo }}</td></tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
  styles: `
    .ayuda { color: var(--gris); margin-top: -8px; }
    .mapa { height: 640px; padding: 0; overflow: hidden; position: sticky; top: 16px; }
    .lado { display: flex; flex-direction: column; gap: 12px; min-width: 0; }
    .buscar { display: flex; gap: 8px; } .buscar input { flex: 1; }
    .lugar { text-align: left; }
    .clic { cursor: pointer; } .clic:hover { background: var(--verde-claro); }
  `,
})
export class Paradas {
  private readonly api = inject(ApiService);
  readonly paradas = resource({ loader: () => this.api.paradas() });
  readonly lugares = signal<LugarOsm[]>([]);
  readonly editando = signal<number | null>(null);
  readonly aviso = signal<string | null>(null);
  readonly avisoError = signal(false);
  readonly nueva = signal<{ lat: number; lon: number } | null>(null);
  readonly primeraCarga = computed(() => this.nueva() == null && this.editando() == null);
  q = '';
  form: ParadaForm = { ...VACIA };

  readonly puntos = computed<PuntoMapa[]>(() => {
    const lista: PuntoMapa[] = (this.paradas.value() ?? []).map((p) => ({
      id: p.id, lat: p.ubicacion.lat, lon: p.ubicacion.lon, etiqueta: p.nombre,
      color: p.id === this.editando() ? '#F28C28' : '#1B7F5C', grande: p.tipo === 'TERMINAL',
    }));
    const n = this.nueva();
    if (n) lista.push({ id: -1, lat: n.lat, lon: n.lon, etiqueta: 'Nueva', color: '#F28C28', grande: true });
    return lista;
  });

  async buscar() {
    if (!this.q.trim()) return;
    try {
      this.lugares.set(await buscarLugar(this.q.trim()));
      if (!this.lugares().length) this.mostrar('Sin resultados en OpenStreetMap', true);
    } catch (e) {
      this.mostrar(mensajeError(e), true);
    }
  }

  usarLugar(l: LugarOsm) {
    this.form = { ...this.form, nombre: l.nombre, ciudad: l.ciudad, provincia: l.provincia, lat: l.lat, lon: l.lon, osmId: l.osmId };
    this.nueva.set({ lat: l.lat, lon: l.lon });
    this.lugares.set([]);
  }

  ubicar(p: { lat: number; lon: number }) {
    this.form = { ...this.form, lat: Number(p.lat.toFixed(6)), lon: Number(p.lon.toFixed(6)) };
    this.nueva.set(p);
  }

  editarPorId(id: number) {
    const p = this.paradas.value()?.find((x) => x.id === id);
    if (p) this.editar(p);
  }

  editar(p: Parada) {
    this.editando.set(p.id);
    this.nueva.set(null);
    this.form = { nombre: p.nombre, ciudad: p.ciudad, provincia: p.provincia, tipo: p.tipo, lat: p.ubicacion.lat, lon: p.ubicacion.lon };
  }

  limpiar() {
    this.editando.set(null);
    this.nueva.set(null);
    this.form = { ...VACIA };
  }

  async guardar() {
    try {
      const id = this.editando();
      id ? await this.api.editarParada(id, this.form) : await this.api.crearParada(this.form);
      this.paradas.reload();
      this.limpiar();
      this.mostrar('Parada guardada', false);
    } catch (e) {
      this.mostrar(mensajeError(e), true);
    }
  }

  private mostrar(m: string, error: boolean) {
    this.aviso.set(m);
    this.avisoError.set(error);
  }
}
