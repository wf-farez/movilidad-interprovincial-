package ec.movilidad.tracking;

import ec.movilidad.common.Geo.LatLon;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/publico/viajes")
public class TrackingPublicoController {

    private final TrackingService tracking;

    public TrackingPublicoController(TrackingService tracking) {
        this.tracking = tracking;
    }

    /** Estela del bus. La posición en vivo llega por WebSocket en /topic/viajes/{id}. */
    @GetMapping("/{id}/recorrido")
    public List<LatLon> recorrido(@PathVariable Long id) {
        return tracking.recorrido(id);
    }
}
