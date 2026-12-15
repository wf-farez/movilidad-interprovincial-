package ec.movilidad.catalogo;

import ec.movilidad.common.Geo;
import ec.movilidad.common.Geo.LatLon;

import java.math.BigDecimal;
import java.util.List;

public final class CatalogoDtos {

    private CatalogoDtos() {
    }

    public record CooperativaDto(Long id, String nombre, String telefono, String email, String colorHex) {
        public static CooperativaDto de(Cooperativa c) {
            return new CooperativaDto(c.getId(), c.getNombre(), c.getTelefono(), c.getEmail(), c.getColorHex());
        }
    }

    public record ParadaDto(Long id, String nombre, String ciudad, String provincia, TipoParada tipo, LatLon ubicacion) {
        public static ParadaDto de(Parada p) {
            return new ParadaDto(p.getId(), p.getNombre(), p.getCiudad(), p.getProvincia(), p.getTipo(),
                    LatLon.de(p.getUbicacion()));
        }
    }

    public record ParadaEnRutaDto(int orden, ParadaDto parada, int minutosDesdeOrigen, BigDecimal tarifaDesdeOrigen) {
        public static ParadaEnRutaDto de(ParadaEnRuta p) {
            return new ParadaEnRutaDto(p.getOrden(), ParadaDto.de(p.getParada()), p.getMinutosDesdeOrigen(),
                    p.getTarifaDesdeOrigen());
        }
    }

    public record RutaResumenDto(Long id, String codigo, String nombre, CooperativaDto cooperativa,
                                 String origen, String destino, int duracionMin, BigDecimal tarifa) {
        public static RutaResumenDto de(Ruta r) {
            List<ParadaEnRuta> ps = r.getParadas();
            ParadaEnRuta ultima = ps.isEmpty() ? null : ps.getLast();
            return new RutaResumenDto(r.getId(), r.getCodigo(), r.getNombre(), CooperativaDto.de(r.getCooperativa()),
                    ps.isEmpty() ? null : ps.getFirst().getParada().getCiudad(),
                    ultima == null ? null : ultima.getParada().getCiudad(),
                    ultima == null ? 0 : ultima.getMinutosDesdeOrigen(),
                    ultima == null ? BigDecimal.ZERO : ultima.getTarifaDesdeOrigen());
        }
    }

    /** Ruta completa. El trazado va como lista de [lat, lon] listo para dibujar en el mapa. */
    public record RutaDetalleDto(Long id, String codigo, String nombre, boolean activa, CooperativaDto cooperativa,
                                 List<ParadaEnRutaDto> paradas, List<double[]> trazado) {
        public static RutaDetalleDto de(Ruta r) {
            return new RutaDetalleDto(r.getId(), r.getCodigo(), r.getNombre(), r.isActiva(),
                    CooperativaDto.de(r.getCooperativa()),
                    r.getParadas().stream().map(ParadaEnRutaDto::de).toList(),
                    Geo.latLons(r.getTrazado()));
        }
    }

    public record UnidadDto(Long id, int numero, String placa, int capacidad, EstadoUnidad estado) {
        public static UnidadDto de(Unidad u) {
            return new UnidadDto(u.getId(), u.getNumero(), u.getPlaca(), u.getCapacidad(), u.getEstado());
        }
    }
}
