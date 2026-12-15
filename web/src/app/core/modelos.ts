export interface LatLon { lat: number; lon: number; }

export type Rol = 'PASAJERO' | 'CONDUCTOR' | 'ADMIN_COOPERATIVA' | 'SUPERADMIN';

export interface Usuario {
  id: number; email: string; nombre: string; rol: Rol;
  cooperativaId: number | null; cooperativa: string | null;
}

export interface Cooperativa { id: number; nombre: string; telefono?: string; email?: string; colorHex?: string; }

export type TipoParada = 'TERMINAL' | 'PARADA';
export interface Parada {
  id: number; nombre: string; ciudad: string; provincia: string; tipo: TipoParada; ubicacion: LatLon;
}

export interface ParadaEnRuta { orden: number; parada: Parada; minutosDesdeOrigen: number; tarifaDesdeOrigen: number; }

export interface Ruta {
  id: number; codigo: string; nombre: string; activa: boolean; cooperativa: Cooperativa;
  paradas: ParadaEnRuta[]; trazado: [number, number][];
}

export type EstadoUnidad = 'ACTIVA' | 'MANTENIMIENTO' | 'INACTIVA';
export interface Unidad { id: number; numero: number; placa: string; capacidad: number; estado: EstadoUnidad; }

export interface Conductor { id: number; email: string; nombre: string; telefono?: string; activo: boolean; }

export type EstadoViaje = 'PROGRAMADO' | 'EN_CURSO' | 'FINALIZADO' | 'CANCELADO';
export interface Viaje {
  id: number; rutaId: number; ruta: string; cooperativa: Cooperativa; unidad: Unidad;
  conductorId: number | null; salida: string; estado: EstadoViaje; retrasoMin: number;
  ultimaPosicion: LatLon | null; ultimaPosicionEn: string | null;
}

export interface PasajeroManifiesto { asiento: number; pasajero: string; subida: string; bajada: string; estado: string; }

export interface Comunicado {
  id: number; cooperativaId: number; cooperativa: string; rutaId: number | null;
  titulo: string; contenido: string; publicadoEn: string; vigenteHasta: string | null;
}

export type EstadoReporte = 'ABIERTO' | 'EN_REVISION' | 'CERRADO';
export interface Reporte {
  id: number; viajeId: number; ruta: string; pasajero: string; tipo: string; descripcion: string | null;
  ubicacion: LatLon | null; estado: EstadoReporte; creadoEn: string;
}

export interface Resumen {
  viajesHoy: number; enCurso: number; conRetraso: number; reportesAbiertos: number; calificacionPromedio: number;
}

export interface EtaParada { paradaId: number; nombre: string; llegadaEstimada: string; }
export interface EventoViaje {
  tipo: 'POSICION' | 'ESTADO' | 'RETRASO'; viajeId: number; estado: EstadoViaje; retrasoMin: number;
  posicion: LatLon | null; velocidadKmh: number | null; progreso: number | null;
  proximasParadas: EtaParada[]; en: string;
}
