package ec.movilidad.tracking;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
public class Notificador {

    private final SimpMessagingTemplate broker;

    public Notificador(SimpMessagingTemplate broker) {
        this.broker = broker;
    }

    public void viaje(EventoViaje evento) {
        broker.convertAndSend("/topic/viajes/" + evento.viajeId(), evento);
    }

    public void comunicado(Long cooperativaId, Object comunicado) {
        broker.convertAndSend("/topic/cooperativas/" + cooperativaId + "/comunicados", comunicado);
    }
}
