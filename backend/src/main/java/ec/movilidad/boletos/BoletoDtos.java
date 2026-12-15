package ec.movilidad.boletos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class BoletoDtos {

    private BoletoDtos() {
    }

    public record CompraRequest(@NotNull Long viajeId, @NotNull @Min(1) Integer asiento,
                                @NotNull Long subidaId, @NotNull Long bajadaId) {
    }

    public record CalificacionRequest(@NotNull @Min(1) @Max(5) Short estrellas, @Size(max = 1000) String comentario) {
    }

    public record BoletoDto(Long id, UUID codigo, Long viajeId, String ruta, Instant salidaViaje, int asiento,
                            String subida, String bajada, BigDecimal precio, EstadoBoleto estado, Instant creadoEn) {
        public static BoletoDto de(Boleto b) {
            return new BoletoDto(b.getId(), b.getCodigo(), b.getViaje().getId(), b.getViaje().getRuta().getNombre(),
                    b.getViaje().getSalida(), b.getAsiento(), b.getSubida().getNombre(), b.getBajada().getNombre(),
                    b.getPrecio(), b.getEstado(), b.getCreadoEn());
        }
    }

    /** Fila del manifiesto de pasajeros que ve la cooperativa o el conductor. */
    public record PasajeroManifiestoDto(int asiento, String pasajero, String subida, String bajada, EstadoBoleto estado) {
        public static PasajeroManifiestoDto de(Boleto b) {
            return new PasajeroManifiestoDto(b.getAsiento(), b.getPasajero().getNombre(), b.getSubida().getNombre(),
                    b.getBajada().getNombre(), b.getEstado());
        }
    }
}
