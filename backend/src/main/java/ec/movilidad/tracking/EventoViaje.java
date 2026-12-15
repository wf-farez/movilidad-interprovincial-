package ec.movilidad.tracking;

import ec.movilidad.common.Geo.LatLon;
import ec.movilidad.viajes.EstadoViaje;

import java.time.Instant;
import java.util.List;

/** Mensaje que reciben en vivo los suscriptores de /topic/viajes/{id}. */
public record EventoViaje(Tipo tipo, Long viajeId, EstadoViaje estado, int retrasoMin,
                          LatLon posicion, Float velocidadKmh, Double progreso,
                          List<EtaParada> proximasParadas, Instant en) {

    public enum Tipo { POSICION, ESTADO, RETRASO }

    public record EtaParada(Long paradaId, String nombre, Instant llegadaEstimada) {
    }
}
