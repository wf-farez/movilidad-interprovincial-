/**
 * Servicios públicos de OpenStreetMap usados desde el panel (uso ligero, interactivo):
 * - OSRM: trazado por carretera y duración entre paradas.
 * - Nominatim: búsqueda de lugares para ubicar paradas.
 * En producción conviene apuntar a instancias propias o de un proveedor.
 */
const OSRM = 'https://router.project-osrm.org';
const NOMINATIM = 'https://nominatim.openstreetmap.org';

export interface TrazadoOsrm { coords: [number, number][]; minutosPorTramo: number[]; distanciaKm: number; }

export async function trazarRuta(puntos: { lat: number; lon: number }[]): Promise<TrazadoOsrm> {
  const ruta = puntos.map((p) => `${p.lon},${p.lat}`).join(';');
  const r = await fetch(`${OSRM}/route/v1/driving/${ruta}?overview=full&geometries=geojson`);
  if (!r.ok) throw new Error('OSRM no respondió');
  const j = await r.json();
  if (j.code !== 'Ok') throw new Error('OSRM no encontró una ruta por carretera');
  const ruta0 = j.routes[0];
  return {
    coords: (ruta0.geometry.coordinates as [number, number][]).map(([lon, lat]) => [lat, lon]),
    // Un bus va más lento que un auto: se aplica un factor de 1.3 y paradas de 1 minuto.
    minutosPorTramo: (ruta0.legs as { duration: number }[]).map((l) => Math.round((l.duration / 60) * 1.3) + 1),
    distanciaKm: Math.round(ruta0.distance / 100) / 10,
  };
}

export interface LugarOsm { nombre: string; lat: number; lon: number; osmId: number; ciudad: string; provincia: string; }

export async function buscarLugar(q: string): Promise<LugarOsm[]> {
  const url = `${NOMINATIM}/search?format=jsonv2&addressdetails=1&countrycodes=ec&limit=6&accept-language=es&q=${encodeURIComponent(q)}`;
  const r = await fetch(url);
  if (!r.ok) throw new Error('Nominatim no respondió');
  const lista = (await r.json()) as {
    name: string; display_name: string; lat: string; lon: string; osm_id: number;
    address?: Record<string, string>;
  }[];
  return lista.map((x) => ({
    nombre: x.name || x.display_name.split(',')[0],
    lat: Number(x.lat),
    lon: Number(x.lon),
    osmId: x.osm_id,
    ciudad: x.address?.['city'] ?? x.address?.['town'] ?? x.address?.['village'] ?? x.address?.['county'] ?? '',
    provincia: (x.address?.['state'] ?? '').replace(/^Provincia (de(l)? )?/, ''),
  }));
}
