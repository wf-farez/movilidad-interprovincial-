export const ZONA = 'America/Guayaquil';

/** Fecha de hoy en Ecuador como YYYY-MM-DD. */
export const hoyEcuador = (dias = 0) =>
  new Date(Date.now() + dias * 86_400_000).toLocaleDateString('en-CA', { timeZone: ZONA });

export const hora = (iso: string | null | undefined) =>
  iso ? new Date(iso).toLocaleTimeString('es-EC', { hour: '2-digit', minute: '2-digit', timeZone: ZONA }) : '';

export const fechaHora = (iso: string | null | undefined) =>
  iso ? new Date(iso).toLocaleString('es-EC', { dateStyle: 'medium', timeStyle: 'short', timeZone: ZONA }) : '';
