package ec.movilidad.feedback;

import ec.movilidad.common.Geo.LatLon;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class FeedbackDtos {

    private FeedbackDtos() {
    }

    public record ComunicadoDto(Long id, Long cooperativaId, String cooperativa, Long rutaId, String titulo,
                                String contenido, Instant publicadoEn, Instant vigenteHasta) {
        public static ComunicadoDto de(Comunicado c) {
            return new ComunicadoDto(c.getId(), c.getCooperativa().getId(), c.getCooperativa().getNombre(),
                    c.getRuta() == null ? null : c.getRuta().getId(), c.getTitulo(), c.getContenido(),
                    c.getPublicadoEn(), c.getVigenteHasta());
        }
    }

    public record ReporteRequest(@NotNull TipoReporte tipo, @Size(max = 2000) String descripcion, LatLon ubicacion) {
    }

    public record ReporteDto(Long id, Long viajeId, String ruta, String pasajero, TipoReporte tipo,
                             String descripcion, LatLon ubicacion, EstadoReporte estado, Instant creadoEn) {
        public static ReporteDto de(Reporte r) {
            return new ReporteDto(r.getId(), r.getViaje().getId(), r.getViaje().getRuta().getNombre(),
                    r.getPasajero().getNombre(), r.getTipo(), r.getDescripcion(), LatLon.de(r.getUbicacion()),
                    r.getEstado(), r.getCreadoEn());
        }
    }

    public record ComunicadoRequest(Long rutaId, @NotBlank @Size(max = 150) String titulo,
                                    @NotBlank @Size(max = 5000) String contenido, Instant vigenteHasta) {
    }
}
