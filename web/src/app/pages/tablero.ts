import { Component, OnDestroy, computed, inject, resource, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { ApiService } from '../core/api.service';
import { EventoViaje, Viaje } from '../core/modelos';
import { TiempoRealService } from '../core/tiempo-real.service';
import { hora, hoyEcuador } from '../core/util';
import { BusMapa, LineaMapa, Mapa } from '../shared/mapa';

/** Portada: cifras del día y la flota en vivo sobre el mapa. */
@Component({
  selector: 'app-tablero',
  imports: [Mapa, RouterLink],
  template: `
    <h1>Hoy</h1>
    <section class="cifras">
      @let r = resumen.value();
      <div class="tarjeta"><span>Viajes hoy</span><strong>{{ r?.viajesHoy ?? '–' }}</strong></div>
      <div class="tarjeta"><span>En curso</span><strong>{{ r?.enCurso ?? '–' }}</strong></div>
      <div class="tarjeta"><span>Con retraso (10+ min)</span><strong>{{ r?.conRetraso ?? '–' }}</strong></div>
      <div class="tarjeta"><span>Reportes abiertos</span><strong><a routerLink="/reportes">{{ r?.reportesAbiertos ?? '–' }}</a></strong></div>
      <div class="tarjeta"><span>Calificación</span><strong>{{ r?.calificacionPromedio ? r!.calificacionPromedio + ' ★' : '–' }}</strong></div>
    </section>

    <section class="grid-2">
      <div class="tarjeta mapa"><app-mapa [lineas]="lineas()" [buses]="buses()" /></div>
      <div class="tarjeta">
        <h2>Buses en ruta</h2>
        @for (v of enRuta(); track v.id) {
          <div class="bus">
            <div>
              <strong>Unidad {{ v.unidad.numero }}</strong> · {{ v.ruta }}<br />
              <small>Salió {{ hora(v.salida) }} · {{ siguiente(v.id) }}</small>
            </div>
            <span class="etiqueta" [class.CANCELADO]="retraso(v) >= 10" [class.EN_CURSO]="retraso(v) < 10">
              {{ retraso(v) > 2 ? '+' + retraso(v) + ' min' : 'A tiempo' }}
            </span>
          </div>
        } @empty {
          <p class="vacio">No hay buses en ruta en este momento.</p>
        }
        <h2 class="proximos">Próximas salidas</h2>
        @for (v of proximos(); track v.id) {
          <div class="bus"><div>{{ hora(v.salida) }} · {{ v.ruta }} · Unidad {{ v.unidad.numero }}</div></div>
        } @empty {
          <p class="vacio">No quedan salidas hoy.</p>
        }
      </div>
    </section>
  `,
  styles: `
    .cifras { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 12px; margin-bottom: 16px; }
    .cifras span { color: var(--gris); font-size: 0.85rem; }
    .cifras strong { display: block; font-size: 1.8rem; margin-top: 4px; }
    .mapa { height: 520px; padding: 0; overflow: hidden; }
    .bus { display: flex; justify-content: space-between; align-items: center; gap: 8px; padding: 8px 0;
           border-bottom: 1px solid var(--borde); }
    .proximos { margin-top: 20px; }
  `,
})
export class Tablero implements OnDestroy {
  private readonly api = inject(ApiService);
  private readonly tr = inject(TiempoRealService);
  protected readonly hora = hora;

  readonly resumen = resource({ loader: () => this.api.resumen() });
  readonly rutas = resource({ loader: () => this.api.rutas() });
  readonly viajes = resource({ loader: () => this.api.viajes(hoyEcuador()) });

  /** Últimos eventos en vivo por viaje. */
  private readonly eventos = signal(new Map<number, EventoViaje>());
  private readonly bajas: (() => void)[] = [];

  readonly enRuta = computed(() =>
    (this.viajes.value() ?? []).filter((v) => (this.eventos().get(v.id)?.estado ?? v.estado) === 'EN_CURSO'));
  readonly proximos = computed(() =>
    (this.viajes.value() ?? []).filter((v) => v.estado === 'PROGRAMADO' && new Date(v.salida) > new Date()).slice(0, 6));

  readonly lineas = computed<LineaMapa[]>(() =>
    (this.rutas.value() ?? []).map((r) => ({ id: String(r.id), coords: r.trazado, color: r.cooperativa.colorHex ?? '#1B7F5C' })));

  readonly buses = computed<BusMapa[]>(() =>
    this.enRuta().flatMap((v) => {
      const pos = this.eventos().get(v.id)?.posicion ?? v.ultimaPosicion;
      return pos ? [{ id: v.id, lat: pos.lat, lon: pos.lon, etiqueta: String(v.unidad.numero), alerta: this.retraso(v) >= 10 }] : [];
    }));

  constructor() {
    // Se suscribe a todos los viajes del día: así detecta también los que arrancan después.
    const observar = setInterval(() => this.suscribir(), 2000);
    this.bajas.push(() => clearInterval(observar));
  }

  private readonly suscritos = new Set<number>();
  private suscribir() {
    for (const v of this.viajes.value() ?? []) {
      if (this.suscritos.has(v.id) || v.estado === 'FINALIZADO' || v.estado === 'CANCELADO') continue;
      this.suscritos.add(v.id);
      this.bajas.push(this.tr.viaje(v.id, (e) => {
        const m = new Map(this.eventos());
        const previo = m.get(v.id);
        m.set(v.id, { ...e, posicion: e.posicion ?? previo?.posicion ?? null,
          proximasParadas: e.proximasParadas.length ? e.proximasParadas : previo?.proximasParadas ?? [] });
        this.eventos.set(m);
      }));
    }
  }

  retraso(v: Viaje) {
    return this.eventos().get(v.id)?.retrasoMin ?? v.retrasoMin;
  }

  siguiente(id: number) {
    const p = this.eventos().get(id)?.proximasParadas[0];
    return p ? `próxima: ${p.nombre} a las ${hora(p.llegadaEstimada)}` : 'esperando GPS';
  }

  ngOnDestroy() {
    this.bajas.forEach((f) => f());
  }
}
