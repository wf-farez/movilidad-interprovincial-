import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, computed, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { AuthService } from './auth.service';
import { CONFIG } from './config';
import {
  Comunicado, Conductor, Cooperativa, EstadoReporte, EstadoUnidad, Parada, PasajeroManifiesto, Reporte, Resumen,
  Ruta, TipoParada, Unidad, Viaje,
} from './modelos';

export interface UnidadForm { numero: number; placa: string; capacidad: number; estado?: EstadoUnidad; }
export interface ParadaForm {
  nombre: string; ciudad: string; provincia: string; tipo: TipoParada; lat: number; lon: number; osmId?: number | null;
}
export interface RutaForm {
  codigo: string; nombre: string; activa?: boolean; trazado?: [number, number][] | null;
  paradas: { paradaId: number; minutosDesdeOrigen: number; tarifaDesdeOrigen: number }[];
}
export interface ProgramacionForm {
  rutaId: number; unidadId: number; conductorId: number | null; desde: string; hasta: string; horas: string[];
}

/** Cliente del API. Todas las llamadas del panel van con la cooperativa activa. */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly base = CONFIG.apiUrl;

  /** Parámetro cooperativaId solo cuando opera el superadmin. */
  private readonly coop = computed(() => {
    const id = this.auth.esSuperadmin() ? this.auth.cooperativaElegida() : null;
    return id == null ? new HttpParams() : new HttpParams().set('cooperativaId', id);
  });

  private get<T>(url: string, params = this.coop()) {
    return firstValueFrom(this.http.get<T>(this.base + url, { params }));
  }
  private send<T>(metodo: 'POST' | 'PUT' | 'PATCH' | 'DELETE', url: string, body?: unknown, params = this.coop()) {
    return firstValueFrom(this.http.request<T>(metodo, this.base + url, { body, params }));
  }

  // Público
  cooperativas = () => this.get<Cooperativa[]>('/api/publico/cooperativas', new HttpParams());
  paradas = () => this.get<Parada[]>('/api/publico/paradas', new HttpParams());
  comunicados = () => this.get<Comunicado[]>('/api/publico/comunicados');

  // Panel
  resumen = () => this.get<Resumen>('/api/admin/resumen');

  unidades = () => this.get<Unidad[]>('/api/admin/unidades');
  crearUnidad = (u: UnidadForm) => this.send<Unidad>('POST', '/api/admin/unidades', u);
  editarUnidad = (id: number, u: UnidadForm) => this.send<Unidad>('PUT', `/api/admin/unidades/${id}`, u);

  conductores = () => this.get<Conductor[]>('/api/admin/conductores');
  crearConductor = (c: { email: string; password: string; nombre: string; telefono?: string }) =>
    this.send<Conductor>('POST', '/api/admin/conductores', c);

  crearParada = (p: ParadaForm) => this.send<Parada>('POST', '/api/admin/paradas', p);
  editarParada = (id: number, p: ParadaForm) => this.send<Parada>('PUT', `/api/admin/paradas/${id}`, p);

  rutas = () => this.get<Ruta[]>('/api/admin/rutas');
  crearRuta = (r: RutaForm) => this.send<Ruta>('POST', '/api/admin/rutas', r);
  editarRuta = (id: number, r: RutaForm) => this.send<Ruta>('PUT', `/api/admin/rutas/${id}`, r);

  viajes = (fecha: string) => this.get<Viaje[]>('/api/admin/viajes', this.coop().set('fecha', fecha));
  programar = (p: ProgramacionForm) => this.send<Viaje[]>('POST', '/api/admin/viajes/programar', p);
  retraso = (id: number, minutos: number) => this.send<Viaje>('POST', `/api/admin/viajes/${id}/retraso`, { minutos });
  cancelarViaje = (id: number) => this.send<Viaje>('POST', `/api/admin/viajes/${id}/cancelar`);
  pasajeros = (id: number) => this.get<PasajeroManifiesto[]>(`/api/admin/viajes/${id}/pasajeros`);

  publicar = (c: { titulo: string; contenido: string; rutaId: number | null; vigenteHasta: string | null }) =>
    this.send<Comunicado>('POST', '/api/admin/comunicados', c);
  retirarComunicado = (id: number) => this.send<void>('DELETE', `/api/admin/comunicados/${id}`);

  reportes = () => this.get<Reporte[]>('/api/admin/reportes');
  estadoReporte = (id: number, estado: EstadoReporte) =>
    this.send<Reporte>('PATCH', `/api/admin/reportes/${id}`, { estado });
}
