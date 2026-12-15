package ec.movilidad.feedback;

import ec.movilidad.auth.UsuarioActual;
import ec.movilidad.boletos.BoletoRepository;
import ec.movilidad.boletos.EstadoBoleto;
import ec.movilidad.common.ConflictoException;
import ec.movilidad.common.Geo;
import ec.movilidad.feedback.FeedbackDtos.ComunicadoDto;
import ec.movilidad.feedback.FeedbackDtos.ReporteDto;
import ec.movilidad.feedback.FeedbackDtos.ReporteRequest;
import ec.movilidad.usuarios.UsuarioRepository;
import ec.movilidad.viajes.ViajeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
public class FeedbackController {

    private final ComunicadoRepository comunicados;
    private final ReporteRepository reportes;
    private final BoletoRepository boletos;
    private final ViajeService viajes;
    private final UsuarioRepository usuarios;

    public FeedbackController(ComunicadoRepository comunicados, ReporteRepository reportes, BoletoRepository boletos,
                              ViajeService viajes, UsuarioRepository usuarios) {
        this.comunicados = comunicados;
        this.reportes = reportes;
        this.boletos = boletos;
        this.viajes = viajes;
        this.usuarios = usuarios;
    }

    @GetMapping("/api/publico/comunicados")
    @Transactional(readOnly = true)
    public List<ComunicadoDto> comunicados(@RequestParam(required = false) Long cooperativaId) {
        return comunicados.vigentes(cooperativaId, Instant.now()).stream().map(ComunicadoDto::de).toList();
    }

    /** Solo quien tiene boleto en el viaje puede reportar un incidente. */
    @PostMapping("/api/viajes/{viajeId}/reportes")
    @PreAuthorize("hasRole('PASAJERO')")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ReporteDto reportar(@PathVariable Long viajeId, @Valid @RequestBody ReporteRequest req) {
        Long pasajeroId = UsuarioActual.get().id();
        if (!boletos.existsByViajeIdAndPasajeroIdAndEstadoNot(viajeId, pasajeroId, EstadoBoleto.CANCELADO)) {
            throw new ConflictoException("Necesitas un boleto de este viaje para reportar");
        }
        Reporte r = new Reporte(viajes.obtener(viajeId), usuarios.getReferenceById(pasajeroId), req.tipo(),
                req.descripcion(), req.ubicacion() == null ? null : Geo.punto(req.ubicacion().lat(), req.ubicacion().lon()));
        return ReporteDto.de(reportes.save(r));
    }
}
