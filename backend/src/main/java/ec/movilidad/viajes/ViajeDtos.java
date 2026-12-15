package ec.movilidad.viajes;

import ec.movilidad.catalogo.CatalogoDtos.CooperativaDto;
import ec.movilidad.catalogo.CatalogoDtos.UnidadDto;
import ec.movilidad.common.Geo.LatLon;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ViajeDtos {

    private ViajeDtos() {
    }

    /** Un resultado de búsqueda: horas y precio ya calculados para el tramo que pidió el pasajero. */
    public record ResultadoBusquedaDto(Long viajeId, CooperativaDto cooperativa, Long rutaId, String ruta,
                                       int unidadNumero, Instant salida, Instant llegada, int retrasoMin,
                                       BigDecimal precio, int asientosDisponibles, EstadoViaje estado) {
    }

    public record ViajeDto(Long id, Long rutaId, String ruta, CooperativaDto cooperativa, UnidadDto unidad,
                           Long conductorId, Instant salida, EstadoViaje estado, int retrasoMin,
                           LatLon ultimaPosicion, Instant ultimaPosicionEn) {
        public static ViajeDto de(Viaje v) {
            return new ViajeDto(v.getId(), v.getRuta().getId(), v.getRuta().getNombre(),
                    CooperativaDto.de(v.getRuta().getCooperativa()), UnidadDto.de(v.getUnidad()),
                    v.getConductor() == null ? null : v.getConductor().getId(),
                    v.getSalida(), v.getEstado(), v.getRetrasoMin(),
                    LatLon.de(v.getUltimaPosicion()), v.getUltimaPosicionEn());
        }
    }

    public record AsientosDto(int capacidad, List<Integer> ocupados) {
    }
}
