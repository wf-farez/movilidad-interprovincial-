import {
  AfterViewInit, Component, ElementRef, OnDestroy, effect, input, output, signal, viewChild,
} from '@angular/core';
import { GeoJSONSource, LngLatBounds, Map as MlMap, Marker, NavigationControl, setWorkerUrl } from 'maplibre-gl';

import { CONFIG } from '../core/config';

setWorkerUrl('/maplibre-gl-worker.mjs');

export interface LineaMapa { id: string; coords: [number, number][]; color: string; }
export interface PuntoMapa { id: number; lat: number; lon: number; etiqueta: string; color?: string; grande?: boolean; }
export interface BusMapa { id: number; lat: number; lon: number; etiqueta: string; alerta?: boolean; }

/**
 * Mapa de OpenStreetMap (MapLibre GL + OpenFreeMap). Dibuja líneas y puntos como capas GeoJSON
 * y los buses como marcadores HTML que se mueven sin redibujar todo.
 * Coordenadas de entrada en [lat, lon], igual que el API.
 */
@Component({
  selector: 'app-mapa',
  template: `<div #contenedor class="mapa"></div>`,
  styles: `:host { display: block; height: 100%; min-height: 280px; } .mapa { width: 100%; height: 100%; border-radius: 8px; }`,
})
export class Mapa implements AfterViewInit, OnDestroy {
  readonly lineas = input<LineaMapa[]>([]);
  readonly puntos = input<PuntoMapa[]>([]);
  readonly buses = input<BusMapa[]>([]);
  /** Encuadra automáticamente cuando cambian líneas o puntos. */
  readonly encuadrar = input(true);

  readonly clicMapa = output<{ lat: number; lon: number }>();
  readonly clicPunto = output<number>();

  private readonly contenedor = viewChild.required<ElementRef<HTMLDivElement>>('contenedor');
  private readonly listo = signal(false);
  private mapa?: MlMap;
  private readonly marcadores = new Map<number, Marker>();

  constructor() {
    effect(() => {
      const lineas = this.lineas();
      const puntos = this.puntos();
      if (!this.listo() || !this.mapa) return;
      (this.mapa.getSource('lineas') as GeoJSONSource).setData({
        type: 'FeatureCollection',
        features: lineas.filter((l) => l.coords.length >= 2).map((l) => ({
          type: 'Feature', properties: { color: l.color },
          geometry: { type: 'LineString', coordinates: l.coords.map(([lat, lon]) => [lon, lat]) },
        })),
      });
      (this.mapa.getSource('puntos') as GeoJSONSource).setData({
        type: 'FeatureCollection',
        features: puntos.map((p) => ({
          type: 'Feature', properties: { id: p.id, etiqueta: p.etiqueta, color: p.color ?? '#1B7F5C', radio: p.grande ? 8 : 5 },
          geometry: { type: 'Point', coordinates: [p.lon, p.lat] },
        })),
      });
      if (this.encuadrar()) this.ajustar([...lineas.flatMap((l) => l.coords), ...puntos.map((p) => [p.lat, p.lon] as [number, number])]);
    });

    effect(() => {
      const buses = this.buses();
      if (!this.listo() || !this.mapa) return;
      const vivos = new Set(buses.map((b) => b.id));
      for (const [id, m] of this.marcadores) if (!vivos.has(id)) { m.remove(); this.marcadores.delete(id); }
      for (const b of buses) {
        let m = this.marcadores.get(b.id);
        if (!m) {
          const el = document.createElement('div');
          el.className = 'marcador-bus';
          m = new Marker({ element: el }).setLngLat([b.lon, b.lat]).addTo(this.mapa);
          this.marcadores.set(b.id, m);
        }
        m.setLngLat([b.lon, b.lat]);
        const el = m.getElement();
        el.textContent = b.etiqueta;
        el.classList.toggle('alerta', !!b.alerta);
      }
    });
  }

  ngAfterViewInit(): void {
    const mapa = new MlMap({
      container: this.contenedor().nativeElement,
      style: CONFIG.estiloMapa,
      center: [-79.0, -2.9],
      zoom: 8,
    });
    mapa.addControl(new NavigationControl({ showCompass: false }), 'top-right');
    mapa.on('load', () => {
      mapa.addSource('lineas', { type: 'geojson', data: { type: 'FeatureCollection', features: [] } });
      mapa.addSource('puntos', { type: 'geojson', data: { type: 'FeatureCollection', features: [] } });
      mapa.addLayer({
        id: 'lineas', type: 'line', source: 'lineas',
        layout: { 'line-cap': 'round', 'line-join': 'round' },
        paint: { 'line-color': ['get', 'color'], 'line-width': 5, 'line-opacity': 0.8 },
      });
      mapa.addLayer({
        id: 'puntos', type: 'circle', source: 'puntos',
        paint: {
          'circle-radius': ['get', 'radio'], 'circle-color': '#ffffff',
          'circle-stroke-color': ['get', 'color'], 'circle-stroke-width': 3,
        },
      });
      mapa.addLayer({
        id: 'puntos-etiqueta', type: 'symbol', source: 'puntos',
        layout: { 'text-field': ['get', 'etiqueta'], 'text-font': ['Noto Sans Regular'], 'text-size': 12, 'text-offset': [0, 1.2], 'text-anchor': 'top' },
        paint: { 'text-halo-color': '#ffffff', 'text-halo-width': 1.5 },
      });
      mapa.on('click', 'puntos', (e) => {
        const id = e.features?.[0]?.properties?.['id'];
        if (id != null) this.clicPunto.emit(Number(id));
      });
      mapa.on('click', (e) => {
        if (mapa.queryRenderedFeatures(e.point, { layers: ['puntos'] }).length) return;
        this.clicMapa.emit({ lat: e.lngLat.lat, lon: e.lngLat.lng });
      });
      mapa.on('mouseenter', 'puntos', () => (mapa.getCanvas().style.cursor = 'pointer'));
      mapa.on('mouseleave', 'puntos', () => (mapa.getCanvas().style.cursor = ''));
      this.listo.set(true);
    });
    this.mapa = mapa;
  }

  private ajustar(coords: [number, number][]): void {
    if (!coords.length || !this.mapa) return;
    const b = new LngLatBounds();
    for (const [lat, lon] of coords) b.extend([lon, lat]);
    this.mapa.fitBounds(b, { padding: 50, maxZoom: 14, duration: 500 });
  }

  ngOnDestroy(): void {
    this.mapa?.remove();
  }
}
