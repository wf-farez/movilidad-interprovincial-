package ec.movilidad.admin;

import ec.movilidad.auth.UsuarioActual;
import ec.movilidad.catalogo.*;
import ec.movilidad.catalogo.CatalogoDtos.*;
import ec.movilidad.common.ConflictoException;
import ec.movilidad.common.Geo;
import ec.movilidad.common.NoEncontradoException;
import ec.movilidad.usuarios.Rol;
import ec.movilidad.usuarios.Usuario;
import ec.movilidad.usuarios.UsuarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Gestión de flota, paradas, rutas y conductores de la cooperativa del administrador. */
@RestController
@RequestMapping("/api/admin")
@Transactional
public class AdminCatalogoController {

    private final CooperativaRepository cooperativas;
    private final UnidadRepository unidades;
    private final ParadaRepository paradas;
    private final RutaRepository rutas;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    public AdminCatalogoController(CooperativaRepository cooperativas, UnidadRepository unidades,
                                   ParadaRepository paradas, RutaRepository rutas, UsuarioRepository usuarios,
                                   PasswordEncoder encoder) {
        this.cooperativas = cooperativas;
        this.unidades = unidades;
        this.paradas = paradas;
        this.rutas = rutas;
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    // ---------- Unidades ----------

    public record UnidadRequest(@NotNull @Positive Integer numero,
                                @NotBlank @Pattern(regexp = "[A-Za-z]{3}-?\\d{3,4}", message = "Placa inválida") String placa,
                                @NotNull @Min(1) @Max(80) Integer capacidad, EstadoUnidad estado) {
    }

    @GetMapping("/unidades")
    @Transactional(readOnly = true)
    public List<UnidadDto> unidades(@RequestParam(required = false) Long cooperativaId) {
        return unidades.findByCooperativaIdOrderByNumero(cooperativa(cooperativaId)).stream().map(UnidadDto::de).toList();
    }

    @PostMapping("/unidades")
    @ResponseStatus(HttpStatus.CREATED)
    public UnidadDto crearUnidad(@RequestParam(required = false) Long cooperativaId, @Valid @RequestBody UnidadRequest req) {
        Cooperativa c = cooperativas.getReferenceById(cooperativa(cooperativaId));
        Unidad u = new Unidad(c, req.numero(), req.placa(), req.capacidad());
        if (req.estado() != null) {
            u.setEstado(req.estado());
        }
        return UnidadDto.de(unidades.saveAndFlush(u));
    }

    @PutMapping("/unidades/{id}")
    public UnidadDto editarUnidad(@PathVariable Long id, @Valid @RequestBody UnidadRequest req) {
        Unidad u = unidades.findById(id).orElseThrow(() -> new NoEncontradoException("Unidad", id));
        UsuarioActual.get().exigirCooperativa(u.getCooperativa().getId());
        u.setNumero(req.numero());
        u.setPlaca(req.placa());
        u.setCapacidad(req.capacidad());
        if (req.estado() != null) {
            u.setEstado(req.estado());
        }
        return UnidadDto.de(u);
    }

    // ---------- Paradas (compartidas entre cooperativas) ----------

    public record ParadaRequest(@NotBlank @Size(max = 150) String nombre, @NotBlank String ciudad,
                                @NotBlank String provincia, @NotNull TipoParada tipo,
                                @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
                                @NotNull @DecimalMin("-180") @DecimalMax("180") Double lon, Long osmId) {
    }

    @PostMapping("/paradas")
    @ResponseStatus(HttpStatus.CREATED)
    public ParadaDto crearParada(@Valid @RequestBody ParadaRequest req) {
        Parada p = new Parada(req.nombre(), req.ciudad(), req.provincia(), req.tipo(), Geo.punto(req.lat(), req.lon()));
        p.setOsmId(req.osmId());
        return ParadaDto.de(paradas.save(p));
    }

    @PutMapping("/paradas/{id}")
    public ParadaDto editarParada(@PathVariable Long id, @Valid @RequestBody ParadaRequest req) {
        Parada p = paradas.findById(id).orElseThrow(() -> new NoEncontradoException("Parada", id));
        p.setNombre(req.nombre());
        p.setCiudad(req.ciudad());
        p.setProvincia(req.provincia());
        p.setTipo(req.tipo());
        p.setUbicacion(Geo.punto(req.lat(), req.lon()));
        p.setOsmId(req.osmId());
        return ParadaDto.de(p);
    }

    // ---------- Rutas ----------

    public record ParadaEnRutaRequest(@NotNull Long paradaId, @NotNull @PositiveOrZero Integer minutosDesdeOrigen,
                                      @NotNull @PositiveOrZero BigDecimal tarifaDesdeOrigen) {
    }

    /**
     * El trazado es opcional: el panel web lo calcula con OSRM (sobre datos de OSM) y lo envía como [lat, lon].
     * Si no llega, la ruta funciona igual pero sin estimación de llegada por GPS.
     */
    public record RutaRequest(@NotBlank @Size(max = 20) String codigo, @NotBlank @Size(max = 150) String nombre,
                              @NotNull @Size(min = 2) List<@Valid ParadaEnRutaRequest> paradas,
                              List<double[]> trazado, Boolean activa) {
    }

    @GetMapping("/rutas")
    @Transactional(readOnly = true)
    public List<RutaDetalleDto> rutas(@RequestParam(required = false) Long cooperativaId) {
        return rutas.findByCooperativaIdOrderByNombre(cooperativa(cooperativaId)).stream().map(RutaDetalleDto::de).toList();
    }

    @PostMapping("/rutas")
    @ResponseStatus(HttpStatus.CREATED)
    public RutaDetalleDto crearRuta(@RequestParam(required = false) Long cooperativaId, @Valid @RequestBody RutaRequest req) {
        Ruta r = new Ruta(cooperativas.getReferenceById(cooperativa(cooperativaId)), req.codigo(), req.nombre());
        aplicar(r, req);
        return RutaDetalleDto.de(rutas.saveAndFlush(r));
    }

    @PutMapping("/rutas/{id}")
    public RutaDetalleDto editarRuta(@PathVariable Long id, @Valid @RequestBody RutaRequest req) {
        Ruta r = rutas.findById(id).orElseThrow(() -> new NoEncontradoException("Ruta", id));
        UsuarioActual.get().exigirCooperativa(r.getCooperativa().getId());
        r.setCodigo(req.codigo());
        r.setNombre(req.nombre());
        aplicar(r, req);
        rutas.flush();
        return RutaDetalleDto.de(r);
    }

    private void aplicar(Ruta r, RutaRequest req) {
        List<ParadaEnRuta> lista = new ArrayList<>();
        var vistas = new HashSet<Long>();
        int minutosPrevios = -1;
        BigDecimal tarifaPrevia = BigDecimal.ONE.negate();
        for (int i = 0; i < req.paradas().size(); i++) {
            ParadaEnRutaRequest p = req.paradas().get(i);
            if (!vistas.add(p.paradaId())) {
                throw new IllegalArgumentException("La parada " + p.paradaId() + " está repetida");
            }
            if (i == 0 && (p.minutosDesdeOrigen() != 0 || p.tarifaDesdeOrigen().signum() != 0)) {
                throw new IllegalArgumentException("La primera parada debe tener 0 minutos y tarifa 0");
            }
            if (p.minutosDesdeOrigen() <= minutosPrevios || p.tarifaDesdeOrigen().compareTo(tarifaPrevia) < 0) {
                throw new IllegalArgumentException("Minutos y tarifas deben crecer a lo largo de la ruta");
            }
            minutosPrevios = p.minutosDesdeOrigen();
            tarifaPrevia = p.tarifaDesdeOrigen();
            Parada parada = paradas.findById(p.paradaId()).orElseThrow(() -> new NoEncontradoException("Parada", p.paradaId()));
            lista.add(new ParadaEnRuta(i, parada, p.minutosDesdeOrigen(), p.tarifaDesdeOrigen()));
        }
        r.reemplazarParadas(lista);
        if (req.trazado() != null) {
            if (req.trazado().size() < 2 || req.trazado().stream().anyMatch(c -> c == null || c.length != 2)) {
                throw new IllegalArgumentException("El trazado debe ser una lista de al menos dos pares [lat, lon]");
            }
            r.setTrazado(Geo.linea(req.trazado()));
        }
        if (req.activa() != null) {
            r.setActiva(req.activa());
        }
    }

    // ---------- Conductores ----------

    public record ConductorRequest(@NotBlank @Email String email, @NotBlank @Size(min = 8, max = 72) String password,
                                   @NotBlank String nombre, String telefono) {
    }

    public record ConductorDto(Long id, String email, String nombre, String telefono, boolean activo) {
        static ConductorDto de(Usuario u) {
            return new ConductorDto(u.getId(), u.getEmail(), u.getNombre(), u.getTelefono(), u.isActivo());
        }
    }

    @GetMapping("/conductores")
    @Transactional(readOnly = true)
    public List<ConductorDto> conductores(@RequestParam(required = false) Long cooperativaId) {
        return usuarios.findByCooperativaIdAndRol(cooperativa(cooperativaId), Rol.CONDUCTOR).stream()
                .map(ConductorDto::de).toList();
    }

    @PostMapping("/conductores")
    @ResponseStatus(HttpStatus.CREATED)
    public ConductorDto crearConductor(@RequestParam(required = false) Long cooperativaId,
                                       @Valid @RequestBody ConductorRequest req) {
        if (usuarios.existsByEmailIgnoreCase(req.email())) {
            throw new ConflictoException("Ya existe una cuenta con ese correo");
        }
        Usuario u = new Usuario(req.email(), encoder.encode(req.password()), req.nombre(), Rol.CONDUCTOR,
                cooperativas.getReferenceById(cooperativa(cooperativaId)));
        u.setTelefono(req.telefono());
        return ConductorDto.de(usuarios.save(u));
    }

    /**
     * Cooperativa sobre la que se trabaja: la del admin, o la que indique el superadmin.
     */
    static Long cooperativa(Long solicitada) {
        UsuarioActual yo = UsuarioActual.get();
        if (yo.esSuperadmin()) {
            if (solicitada == null) {
                throw new IllegalArgumentException("Indica cooperativaId");
            }
            return solicitada;
        }
        if (solicitada != null) {
            yo.exigirCooperativa(solicitada);
        }
        return yo.cooperativaId();
    }
}
