package ec.movilidad.boletos;

import ec.movilidad.auth.UsuarioActual;
import ec.movilidad.boletos.BoletoDtos.BoletoDto;
import ec.movilidad.boletos.BoletoDtos.CalificacionRequest;
import ec.movilidad.boletos.BoletoDtos.CompraRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/boletos")
@PreAuthorize("hasRole('PASAJERO')")
public class BoletoController {

    private final BoletoService servicio;
    private final BoletoRepository boletos;

    public BoletoController(BoletoService servicio, BoletoRepository boletos) {
        this.servicio = servicio;
        this.boletos = boletos;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public BoletoDto comprar(@Valid @RequestBody CompraRequest req) {
        return BoletoDto.de(servicio.comprar(UsuarioActual.get().id(), req));
    }

    @GetMapping("/mios")
    @Transactional(readOnly = true)
    public List<BoletoDto> mios() {
        return boletos.dePasajero(UsuarioActual.get().id()).stream().map(BoletoDto::de).toList();
    }

    @PostMapping("/{id}/cancelar")
    @Transactional
    public BoletoDto cancelar(@PathVariable Long id) {
        return BoletoDto.de(servicio.cancelar(UsuarioActual.get().id(), id));
    }

    @PostMapping("/{id}/calificacion")
    @ResponseStatus(HttpStatus.CREATED)
    public void calificar(@PathVariable Long id, @Valid @RequestBody CalificacionRequest req) {
        servicio.calificar(UsuarioActual.get().id(), id, req.estrellas(), req.comentario());
    }
}
