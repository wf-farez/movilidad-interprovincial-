package ec.movilidad.viajes;

import ec.movilidad.viajes.ViajeDtos.AsientosDto;
import ec.movilidad.viajes.ViajeDtos.ResultadoBusquedaDto;
import ec.movilidad.viajes.ViajeDtos.ViajeDto;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/publico/viajes")
@Transactional(readOnly = true)
public class ViajePublicoController {

    private final ViajeService servicio;

    public ViajePublicoController(ViajeService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/buscar")
    public List<ResultadoBusquedaDto> buscar(@RequestParam Long origenId, @RequestParam Long destinoId,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return servicio.buscar(origenId, destinoId, fecha);
    }

    @GetMapping("/{id}")
    public ViajeDto viaje(@PathVariable Long id) {
        return ViajeDto.de(servicio.obtener(id));
    }

    @GetMapping("/{id}/asientos")
    public AsientosDto asientos(@PathVariable Long id) {
        return servicio.asientos(id);
    }
}
