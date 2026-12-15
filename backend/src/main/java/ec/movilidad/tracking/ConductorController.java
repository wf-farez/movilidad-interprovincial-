package ec.movilidad.tracking;

import ec.movilidad.auth.UsuarioActual;
import ec.movilidad.boletos.BoletoDtos.BoletoDto;
import ec.movilidad.boletos.BoletoDtos.PasajeroManifiestoDto;
import ec.movilidad.boletos.BoletoRepository;
import ec.movilidad.boletos.BoletoService;
import ec.movilidad.common.Zona;
import ec.movilidad.viajes.ViajeDtos.ViajeDto;
import ec.movilidad.viajes.ViajeRepository;
import ec.movilidad.viajes.ViajeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/conductor")
public class ConductorController {

    private final TrackingService tracking;
    private final ViajeRepository viajes;
    private final ViajeService viajeService;
    private final BoletoService boletoService;
    private final BoletoRepository boletos;

    public ConductorController(TrackingService tracking, ViajeRepository viajes, ViajeService viajeService,
                               BoletoService boletoService, BoletoRepository boletos) {
        this.tracking = tracking;
        this.viajes = viajes;
        this.viajeService = viajeService;
        this.boletoService = boletoService;
        this.boletos = boletos;
    }

    public record PosicionRequest(@NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
                                  @NotNull @DecimalMin("-180") @DecimalMax("180") Double lon,
                                  @PositiveOrZero Float velocidadKmh) {
    }

    public record AbordajeRequest(@NotNull UUID codigo) {
    }

    /** Viajes asignados al conductor para hoy y mañana. */
    @GetMapping("/viajes")
    @Transactional(readOnly = true)
    public List<ViajeDto> misViajes() {
        LocalDate hoy = LocalDate.now(Zona.ECUADOR);
        return viajes.deConductor(UsuarioActual.get().id(),
                        hoy.atStartOfDay(Zona.ECUADOR).toInstant(), hoy.plusDays(2).atStartOfDay(Zona.ECUADOR).toInstant())
                .stream().map(ViajeDto::de).toList();
    }

    @PostMapping("/viajes/{id}/iniciar")
    @Transactional
    public ViajeDto iniciar(@PathVariable Long id) {
        return ViajeDto.de(tracking.iniciar(UsuarioActual.get().id(), id));
    }

    @PostMapping("/viajes/{id}/finalizar")
    @Transactional
    public ViajeDto finalizar(@PathVariable Long id) {
        return ViajeDto.de(tracking.finalizar(UsuarioActual.get().id(), id));
    }

    @PostMapping("/viajes/{id}/posicion")
    public EventoViaje posicion(@PathVariable Long id, @Valid @RequestBody PosicionRequest req) {
        return tracking.registrarPosicion(UsuarioActual.get().id(), id, req.lat(), req.lon(), req.velocidadKmh());
    }

    @GetMapping("/viajes/{id}/pasajeros")
    @Transactional(readOnly = true)
    public List<PasajeroManifiestoDto> pasajeros(@PathVariable Long id) {
        var v = viajeService.obtener(id);
        if (v.getConductor() == null || !v.getConductor().getId().equals(UsuarioActual.get().id())) {
            throw new AccessDeniedException("El viaje no está asignado a este conductor");
        }
        return boletos.manifiesto(id).stream().map(PasajeroManifiestoDto::de).toList();
    }

    @PostMapping("/abordaje")
    @Transactional
    public BoletoDto abordaje(@Valid @RequestBody AbordajeRequest req) {
        return BoletoDto.de(boletoService.validarAbordaje(UsuarioActual.get().id(), req.codigo()));
    }
}
