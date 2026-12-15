package ec.movilidad.admin;

import ec.movilidad.auth.UsuarioActual;
import ec.movilidad.boletos.BoletoDtos.PasajeroManifiestoDto;
import ec.movilidad.boletos.BoletoRepository;
import ec.movilidad.catalogo.*;
import ec.movilidad.common.ConflictoException;
import ec.movilidad.common.NoEncontradoException;
import ec.movilidad.common.Zona;
import ec.movilidad.feedback.*;
import ec.movilidad.feedback.FeedbackDtos.ComunicadoDto;
import ec.movilidad.feedback.FeedbackDtos.ComunicadoRequest;
import ec.movilidad.feedback.FeedbackDtos.ReporteDto;
import ec.movilidad.tracking.EventoViaje;
import ec.movilidad.tracking.Notificador;
import ec.movilidad.tracking.TrackingService;
import ec.movilidad.usuarios.Rol;
import ec.movilidad.usuarios.Usuario;
import ec.movilidad.usuarios.UsuarioRepository;
import ec.movilidad.viajes.EstadoViaje;
import ec.movilidad.viajes.Viaje;
import ec.movilidad.viajes.ViajeDtos.ViajeDto;
import ec.movilidad.viajes.ViajeRepository;
import ec.movilidad.viajes.ViajeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Viajes, comunicados, reportes y manifiestos de la cooperativa. */
@RestController
@RequestMapping("/api/admin")
@Transactional
public class AdminOperacionController {

    private final ViajeRepository viajes;
    private final ViajeService viajeService;
    private final RutaRepository rutas;
    private final UnidadRepository unidades;
    private final UsuarioRepository usuarios;
    private final BoletoRepository boletos;
    private final ComunicadoRepository comunicados;
    private final ReporteRepository reportes;
    private final CalificacionRepository calificaciones;
    private final CooperativaRepository cooperativas;
    private final TrackingService tracking;
    private final Notificador notificador;

    public AdminOperacionController(ViajeRepository viajes, ViajeService viajeService, RutaRepository rutas,
                                    UnidadRepository unidades, UsuarioRepository usuarios, BoletoRepository boletos,
                                    ComunicadoRepository comunicados, ReporteRepository reportes,
                                    CalificacionRepository calificaciones, CooperativaRepository cooperativas,
                                    TrackingService tracking, Notificador notificador) {
        this.viajes = viajes;
        this.viajeService = viajeService;
        this.rutas = rutas;
        this.unidades = unidades;
        this.usuarios = usuarios;
        this.boletos = boletos;
        this.comunicados = comunicados;
        this.reportes = reportes;
        this.calificaciones = calificaciones;
        this.cooperativas = cooperativas;
        this.tracking = tracking;
        this.notificador = notificador;
    }

    // ---------- Viajes ----------

    /** Programa salidas en lote: por ejemplo, todos los días de la semana a las 06:00, 09:30 y 14:00. */
    public record ProgramacionRequest(@NotNull Long rutaId, @NotNull Long unidadId, Long conductorId,
                                      @NotNull LocalDate desde, @NotNull LocalDate hasta,
                                      @NotEmpty List<LocalTime> horas) {
    }

    public record RetrasoRequest(@NotNull @Min(0) @Max(600) Integer minutos) {
    }

    @GetMapping("/viajes")
    @Transactional(readOnly = true)
    public List<ViajeDto> viajes(@RequestParam(required = false) Long cooperativaId,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        Long coop = AdminCatalogoController.cooperativa(cooperativaId);
        return viajes.deCooperativa(coop, fecha.atStartOfDay(Zona.ECUADOR).toInstant(),
                fecha.plusDays(1).atStartOfDay(Zona.ECUADOR).toInstant()).stream().map(ViajeDto::de).toList();
    }

    @PostMapping("/viajes/programar")
    @ResponseStatus(HttpStatus.CREATED)
    public List<ViajeDto> programar(@Valid @RequestBody ProgramacionRequest req) {
        if (req.hasta().isBefore(req.desde()) || req.desde().plusDays(62).isBefore(req.hasta())) {
            throw new IllegalArgumentException("El rango debe ser de 1 a 62 días");
        }
        UsuarioActual yo = UsuarioActual.get();
        Ruta ruta = rutas.findById(req.rutaId()).orElseThrow(() -> new NoEncontradoException("Ruta", req.rutaId()));
        yo.exigirCooperativa(ruta.getCooperativa().getId());
        Unidad unidad = unidades.findById(req.unidadId()).orElseThrow(() -> new NoEncontradoException("Unidad", req.unidadId()));
        if (!unidad.getCooperativa().getId().equals(ruta.getCooperativa().getId())) {
            throw new IllegalArgumentException("La unidad es de otra cooperativa");
        }
        if (unidad.getEstado() != EstadoUnidad.ACTIVA) {
            throw new ConflictoException("La unidad no está activa");
        }
        Usuario conductor = null;
        if (req.conductorId() != null) {
            conductor = usuarios.findById(req.conductorId())
                    .filter(u -> u.getRol() == Rol.CONDUCTOR && u.getCooperativa().getId().equals(ruta.getCooperativa().getId()))
                    .orElseThrow(() -> new IllegalArgumentException("Conductor inválido"));
        }
        List<Viaje> creados = new ArrayList<>();
        for (LocalDate d = req.desde(); !d.isAfter(req.hasta()); d = d.plusDays(1)) {
            for (LocalTime h : req.horas()) {
                Instant salida = d.atTime(h).atZone(Zona.ECUADOR).toInstant();
                if (!viajes.existsByRutaIdAndSalida(ruta.getId(), salida)) {
                    creados.add(viajes.save(new Viaje(ruta, unidad, conductor, salida)));
                }
            }
        }
        return creados.stream().map(ViajeDto::de).toList();
    }

    @PostMapping("/viajes/{id}/retraso")
    public ViajeDto retraso(@PathVariable Long id, @Valid @RequestBody RetrasoRequest req) {
        Viaje v = propio(id);
        v.setRetrasoMin(req.minutos());
        tracking.publicarCambio(v, EventoViaje.Tipo.RETRASO);
        return ViajeDto.de(v);
    }

    @PostMapping("/viajes/{id}/cancelar")
    public ViajeDto cancelar(@PathVariable Long id) {
        Viaje v = propio(id);
        v.cancelar();
        tracking.publicarCambio(v, EventoViaje.Tipo.ESTADO);
        return ViajeDto.de(v);
    }

    @GetMapping("/viajes/{id}/pasajeros")
    @Transactional(readOnly = true)
    public List<PasajeroManifiestoDto> manifiesto(@PathVariable Long id) {
        propio(id);
        return boletos.manifiesto(id).stream().map(PasajeroManifiestoDto::de).toList();
    }

    private Viaje propio(Long id) {
        Viaje v = viajeService.obtener(id);
        UsuarioActual.get().exigirCooperativa(v.getRuta().getCooperativa().getId());
        return v;
    }

    // ---------- Comunicados ----------

    @PostMapping("/comunicados")
    @ResponseStatus(HttpStatus.CREATED)
    public ComunicadoDto publicar(@RequestParam(required = false) Long cooperativaId,
                                  @Valid @RequestBody ComunicadoRequest req) {
        Long coop = AdminCatalogoController.cooperativa(cooperativaId);
        Ruta ruta = null;
        if (req.rutaId() != null) {
            ruta = rutas.findById(req.rutaId()).filter(r -> r.getCooperativa().getId().equals(coop))
                    .orElseThrow(() -> new IllegalArgumentException("Ruta inválida"));
        }
        Comunicado c = comunicados.save(new Comunicado(cooperativas.getReferenceById(coop), ruta, req.titulo(),
                req.contenido(), req.vigenteHasta()));
        ComunicadoDto dto = ComunicadoDto.de(c);
        notificador.comunicado(coop, dto);
        return dto;
    }

    @DeleteMapping("/comunicados/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retirar(@PathVariable Long id) {
        Comunicado c = comunicados.findById(id).orElseThrow(() -> new NoEncontradoException("Comunicado", id));
        UsuarioActual.get().exigirCooperativa(c.getCooperativa().getId());
        comunicados.delete(c);
    }

    // ---------- Reportes ----------

    public record EstadoReporteRequest(@NotNull EstadoReporte estado) {
    }

    @GetMapping("/reportes")
    @Transactional(readOnly = true)
    public List<ReporteDto> reportes(@RequestParam(required = false) Long cooperativaId) {
        return reportes.deCooperativa(AdminCatalogoController.cooperativa(cooperativaId)).stream()
                .map(ReporteDto::de).toList();
    }

    @PatchMapping("/reportes/{id}")
    public ReporteDto cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoReporteRequest req) {
        Reporte r = reportes.findById(id).orElseThrow(() -> new NoEncontradoException("Reporte", id));
        UsuarioActual.get().exigirCooperativa(r.getViaje().getRuta().getCooperativa().getId());
        r.setEstado(req.estado());
        return ReporteDto.de(r);
    }

    // ---------- Panel ----------

    /** Cifras del día para la portada del panel. */
    @GetMapping("/resumen")
    @Transactional(readOnly = true)
    public Map<String, Object> resumen(@RequestParam(required = false) Long cooperativaId) {
        Long coop = AdminCatalogoController.cooperativa(cooperativaId);
        LocalDate hoy = LocalDate.now(Zona.ECUADOR);
        List<Viaje> deHoy = viajes.deCooperativa(coop, hoy.atStartOfDay(Zona.ECUADOR).toInstant(),
                hoy.plusDays(1).atStartOfDay(Zona.ECUADOR).toInstant());
        long enCurso = deHoy.stream().filter(v -> v.getEstado() == EstadoViaje.EN_CURSO).count();
        long conRetraso = deHoy.stream().filter(v -> v.getRetrasoMin() >= 10).count();
        long reportesAbiertos = reportes.deCooperativa(coop).stream().filter(r -> r.getEstado() == EstadoReporte.ABIERTO).count();
        Double promedio = calificaciones.promedioCooperativa(coop);
        return Map.of(
                "viajesHoy", deHoy.size(),
                "enCurso", enCurso,
                "conRetraso", conRetraso,
                "reportesAbiertos", reportesAbiertos,
                "calificacionPromedio", promedio == null ? 0 : Math.round(promedio * 10) / 10.0);
    }
}
