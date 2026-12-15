package ec.movilidad.tracking;

import ec.movilidad.common.Geo;
import ec.movilidad.common.Geo.LatLon;
import ec.movilidad.tracking.CalculadoraEta.Estimacion;
import ec.movilidad.tracking.EventoViaje.EtaParada;
import ec.movilidad.viajes.Viaje;
import ec.movilidad.viajes.ViajeService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class TrackingService {

    private final ViajeService viajes;
    private final PosicionViajeRepository posiciones;
    private final GeoConsultas geo;
    private final Notificador notificador;
    private final Clock reloj;

    public TrackingService(ViajeService viajes, PosicionViajeRepository posiciones, GeoConsultas geo,
                           Notificador notificador, Clock reloj) {
        this.viajes = viajes;
        this.posiciones = posiciones;
        this.geo = geo;
        this.notificador = notificador;
        this.reloj = reloj;
    }

    @Transactional
    public Viaje iniciar(Long conductorId, Long viajeId) {
        Viaje v = delConductor(conductorId, viajeId);
        v.iniciar();
        notificador.viaje(evento(EventoViaje.Tipo.ESTADO, v, null, null, null, List.of()));
        return v;
    }

    @Transactional
    public Viaje finalizar(Long conductorId, Long viajeId) {
        Viaje v = delConductor(conductorId, viajeId);
        v.finalizar();
        notificador.viaje(evento(EventoViaje.Tipo.ESTADO, v, null, null, null, List.of()));
        return v;
    }

    /** Guarda la posición, recalcula retraso y horas estimadas, y lo publica en vivo. */
    @Transactional
    public EventoViaje registrarPosicion(Long conductorId, Long viajeId, double lat, double lon, Float velocidadKmh) {
        Viaje v = delConductor(conductorId, viajeId);
        Instant ahora = reloj.instant();
        v.registrarPosicion(Geo.punto(lat, lon), ahora);
        posiciones.save(new PosicionViaje(v, Geo.punto(lat, lon), velocidadKmh, ahora));

        Long rutaId = v.getRuta().getId();
        Double avance = geo.avanceEnRuta(rutaId, lat, lon).orElse(null);
        List<EtaParada> etas = List.of();
        if (avance != null) {
            Estimacion est = CalculadoraEta.estimar(geo.paradasConFraccion(rutaId), avance);
            long transcurridos = Duration.between(v.getSalida(), ahora).toMinutes();
            v.setRetrasoMin((int) Math.round(transcurridos - est.minutosProgramadosEnPunto()));
            etas = est.pendientes().stream()
                    .map(p -> new EtaParada(p.paradaId(), p.nombre(),
                            ahora.plusSeconds(Math.round((p.minutosProgramados() - est.minutosProgramadosEnPunto()) * 60))))
                    .toList();
        }
        EventoViaje evento = evento(EventoViaje.Tipo.POSICION, v, new LatLon(lat, lon), velocidadKmh, avance, etas);
        notificador.viaje(evento);
        return evento;
    }

    /** Lo usa el admin de la cooperativa al anunciar un retraso o cancelar. */
    public void publicarCambio(Viaje v, EventoViaje.Tipo tipo) {
        notificador.viaje(evento(tipo, v, LatLon.de(v.getUltimaPosicion()), null, null, List.of()));
    }

    private Viaje delConductor(Long conductorId, Long viajeId) {
        Viaje v = viajes.obtener(viajeId);
        if (v.getConductor() == null || !v.getConductor().getId().equals(conductorId)) {
            throw new AccessDeniedException("El viaje no está asignado a este conductor");
        }
        return v;
    }

    private EventoViaje evento(EventoViaje.Tipo tipo, Viaje v, LatLon pos, Float vel, Double avance,
                               List<EtaParada> etas) {
        return new EventoViaje(tipo, v.getId(), v.getEstado(), v.getRetrasoMin(), pos, vel, avance, etas,
                reloj.instant());
    }

    /** Recorrido reciente para dibujar la estela del bus en el mapa (más antiguo primero). */
    @Transactional(readOnly = true)
    public List<LatLon> recorrido(Long viajeId) {
        List<LatLon> puntos = new ArrayList<>(posiciones.findTop200ByViajeIdOrderByRegistradoEnDesc(viajeId)
                .stream().map(p -> LatLon.de(p.getUbicacion())).toList());
        Collections.reverse(puntos);
        return puntos;
    }
}
