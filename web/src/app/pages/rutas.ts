import { Component, computed, inject, resource, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { ApiService, RutaForm } from '../core/api.service';
import { mensajeError } from '../core/auth.interceptor';
import { Parada, Ruta } from '../core/modelos';
import { trazarRuta } from '../core/osm';
import { LineaMapa, Mapa, PuntoMapa } from '../shared/mapa';

interface Fila { paradaId: number | null; minutos: number; tarifa: number; }

@Component({
  selector: 'app-rutas',
  imports: [FormsModule, Mapa],
  template: `
    <div class="fila cabecera">
      <h1>Rutas</h1>
      <button (click)="nueva()">Nueva ruta</button>
    </div>
    <div class="layout">
      <div class="tarjeta lista">
        @for (r of rutas.value() ?? []; track r.id) {
          <button class="item" [class.sel]="editando() === r.id" (click)="editar(r)">
            <strong>{{ r.codigo }}</strong> {{ r.nombre }}
            <small>{{ r.paradas.length }} paradas{{ r.activa ? '' : ' · inactiva' }}</small>
          </button>
        } @empty { <p class="vacio">Aún no hay rutas.</p> }
      </div>

      <div class="editor">
        <div class="tarjeta mapa">
          <app-mapa [lineas]="lineas()" [puntos]="puntos()" (clicPunto)="agregarDesdeMapa($event)" />
        </div>
        <p class="ayuda">Toca una parada en el mapa para añadirla al final de la ruta.</p>

        <form class="tarjeta" (ngSubmit)="guardar()">
          <div class="campos">
            <label>Código <input name="codigo" [(ngModel)]="codigo" required maxlength="20" /></label>
            <label>Nombre <input name="nombre" [(ngModel)]="nombre" required /></label>
            <label class="check"><input type="checkbox" name="activa" [(ngModel)]="activa" /> Activa</label>
          </div>

          <table>
            <thead><tr><th>#</th><th>Parada</th><th>Minutos desde el origen</th><th>Tarifa desde el origen</th><th></th></tr></thead>
            <tbody>
              @for (f of filas(); track $index; let i = $index) {
                <tr>
                  <td>{{ i + 1 }}</td>
                  <td>
                    <select [name]="'p' + i" [(ngModel)]="f.paradaId" (ngModelChange)="tocar()">
                      @for (p of paradas.value() ?? []; track p.id) { <option [ngValue]="p.id">{{ p.nombre }} ({{ p.ciudad }})</option> }
                    </select>
                  </td>
                  <td><input type="number" min="0" [name]="'m' + i" [(ngModel)]="f.minutos" [disabled]="i === 0" /></td>
                  <td><input type="number" min="0" step="0.05" [name]="'t' + i" [(ngModel)]="f.tarifa" [disabled]="i === 0" /></td>
                  <td class="acciones">
                    <button type="button" class="secundario" (click)="mover(i, -1)" [disabled]="i === 0" title="Subir">↑</button>
                    <button type="button" class="secundario" (click)="mover(i, 1)" [disabled]="i === filas().length - 1" title="Bajar">↓</button>
                    <button type="button" class="peligro" (click)="quitar(i)" title="Quitar">✕</button>
                  </td>
                </tr>
              }
            </tbody>
          </table>

          <div class="fila botones">
            <button type="button" class="secundario" (click)="agregar()">Añadir parada</button>
            <button type="button" class="secundario" (click)="calcularTrazado()" [disabled]="filas().length < 2 || calculando()">
              {{ calculando() ? 'Calculando…' : 'Trazar sobre la vía (OSRM)' }}
            </button>
            <span class="info">{{ infoTrazado() }}</span>
            <button type="submit" class="guardar">{{ editando() ? 'Guardar cambios' : 'Crear ruta' }}</button>
          </div>
          @if (aviso()) { <p [class.error]="avisoError()">{{ aviso() }}</p> }
        </form>
      </div>
    </div>
  `,
  styles: `
    .cabecera { justify-content: space-between; }
    .layout { display: grid; grid-template-columns: 260px minmax(0, 1fr); gap: 16px; }
    @media (max-width: 1000px) { .layout { grid-template-columns: 1fr; } }
    .lista { display: flex; flex-direction: column; gap: 4px; padding: 8px; align-self: start; }
    .item { background: none; color: inherit; border: none; text-align: left; padding: 8px; border-radius: 6px; }
    .item small { display: block; color: var(--gris); }
    .item.sel, .item:hover { background: var(--verde-claro); }
    .editor { display: flex; flex-direction: column; gap: 12px; min-width: 0; }
    .mapa { height: 380px; padding: 0; overflow: hidden; }
    .ayuda { margin: -4px 0 0; color: var(--gris); font-size: 0.85rem; }
    .campos { display: grid; grid-template-columns: 140px 1fr auto; gap: 12px; align-items: end; margin-bottom: 12px; }
    .check { flex-direction: row; align-items: center; }
    td input, td select { width: 100%; }
    .acciones { display: flex; gap: 4px; }
    .acciones button { padding: 3px 8px; }
    .botones { margin-top: 12px; }
    .info { color: var(--gris); font-size: 0.85rem; }
    .guardar { margin-left: auto; }
  `,
})
export class Rutas {
  private readonly api = inject(ApiService);

  readonly rutas = resource({ loader: () => this.api.rutas() });
  readonly paradas = resource({ loader: () => this.api.paradas() });

  readonly editando = signal<number | null>(null);
  readonly filas = signal<Fila[]>([]);
  readonly trazado = signal<[number, number][]>([]);
  readonly calculando = signal(false);
  readonly infoTrazado = signal('');
  readonly aviso = signal<string | null>(null);
  readonly avisoError = signal(false);
  codigo = '';
  nombre = '';
  activa = true;

  /** Cambia cuando se editan las filas a mano, para redibujar el mapa. */
  private readonly version = signal(0);

  private readonly porId = computed(() => new Map((this.paradas.value() ?? []).map((p) => [p.id, p])));

  readonly puntos = computed<PuntoMapa[]>(() => {
    this.version();
    const enRuta = new Set(this.filas().map((f) => f.paradaId));
    return (this.paradas.value() ?? []).map((p) => ({
      id: p.id, lat: p.ubicacion.lat, lon: p.ubicacion.lon, etiqueta: p.nombre,
      color: enRuta.has(p.id) ? '#1B7F5C' : '#9CA3AF', grande: enRuta.has(p.id),
    }));
  });

  readonly lineas = computed<LineaMapa[]>(() => {
    this.version();
    const t = this.trazado();
    if (t.length >= 2) return [{ id: 'trazado', coords: t, color: '#1B7F5C' }];
    // Sin trazado: línea recta entre paradas, en gris.
    const rectas = this.filas().map((f) => this.porId().get(f.paradaId ?? -1)).filter((p): p is Parada => !!p)
      .map((p) => [p.ubicacion.lat, p.ubicacion.lon] as [number, number]);
    return [{ id: 'recta', coords: rectas, color: '#9CA3AF' }];
  });

  nueva() {
    this.editando.set(null);
    this.codigo = '';
    this.nombre = '';
    this.activa = true;
    this.filas.set([{ paradaId: null, minutos: 0, tarifa: 0 }, { paradaId: null, minutos: 30, tarifa: 1 }]);
    this.trazado.set([]);
    this.infoTrazado.set('');
    this.aviso.set(null);
  }

  editar(r: Ruta) {
    this.editando.set(r.id);
    this.codigo = r.codigo;
    this.nombre = r.nombre;
    this.activa = r.activa;
    this.filas.set(r.paradas.map((p) => ({ paradaId: p.parada.id, minutos: p.minutosDesdeOrigen, tarifa: p.tarifaDesdeOrigen })));
    this.trazado.set(r.trazado);
    this.infoTrazado.set(r.trazado.length ? 'Trazado guardado' : 'Sin trazado');
    this.aviso.set(null);
  }

  tocar() {
    this.version.update((v) => v + 1);
  }

  agregar(paradaId: number | null = null) {
    const ult = this.filas().at(-1);
    this.filas.update((f) => [...f, { paradaId, minutos: (ult?.minutos ?? 0) + 15, tarifa: (ult?.tarifa ?? 0) + 0.5 }]);
    this.trazado.set([]);
  }

  agregarDesdeMapa(id: number) {
    if (this.filas().some((f) => f.paradaId === id)) return;
    const vacia = this.filas().findIndex((f) => f.paradaId == null);
    if (vacia >= 0) {
      this.filas.update((f) => f.map((x, i) => (i === vacia ? { ...x, paradaId: id } : x)));
      this.trazado.set([]);
    } else {
      this.agregar(id);
    }
  }

  mover(i: number, d: number) {
    this.filas.update((f) => {
      const c = [...f];
      [c[i], c[i + d]] = [c[i + d], c[i]];
      return c;
    });
    this.trazado.set([]);
  }

  quitar(i: number) {
    this.filas.update((f) => f.filter((_, j) => j !== i));
    this.trazado.set([]);
  }

  async calcularTrazado() {
    const ps = this.filas().map((f) => this.porId().get(f.paradaId ?? -1));
    if (ps.some((p) => !p)) return this.mostrar('Elige todas las paradas antes de trazar', true);
    this.calculando.set(true);
    try {
      const t = await trazarRuta(ps.map((p) => p!.ubicacion));
      this.trazado.set(t.coords);
      // Sugiere minutos acumulados a partir de la duración por carretera.
      let acum = 0;
      this.filas.update((f) => f.map((x, i) => {
        if (i > 0) acum += t.minutosPorTramo[i - 1];
        return { ...x, minutos: acum };
      }));
      this.infoTrazado.set(`${t.distanciaKm} km por carretera · tiempos sugeridos`);
    } catch (e) {
      this.mostrar(mensajeError(e), true);
    } finally {
      this.calculando.set(false);
    }
  }

  async guardar() {
    const f = this.filas();
    if (f.some((x) => x.paradaId == null)) return this.mostrar('Hay filas sin parada', true);
    const datos: RutaForm = {
      codigo: this.codigo.trim(), nombre: this.nombre.trim(), activa: this.activa,
      trazado: this.trazado().length >= 2 ? this.trazado() : null,
      paradas: f.map((x, i) => ({
        paradaId: x.paradaId!, minutosDesdeOrigen: i === 0 ? 0 : Number(x.minutos), tarifaDesdeOrigen: i === 0 ? 0 : Number(x.tarifa),
      })),
    };
    try {
      const id = this.editando();
      const r = id ? await this.api.editarRuta(id, datos) : await this.api.crearRuta(datos);
      this.rutas.reload();
      this.editar(r);
      this.mostrar('Ruta guardada', false);
    } catch (e) {
      this.mostrar(mensajeError(e), true);
    }
  }

  private mostrar(m: string, error: boolean) {
    this.aviso.set(m);
    this.avisoError.set(error);
  }
}
