package ec.movilidad.catalogo;

import ec.movilidad.catalogo.CatalogoDtos.*;
import ec.movilidad.common.NoEncontradoException;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/publico")
@Validated
@Transactional(readOnly = true)
public class CatalogoPublicoController {

    private final CooperativaRepository cooperativas;
    private final ParadaRepository paradas;
    private final RutaRepository rutas;

    public CatalogoPublicoController(CooperativaRepository cooperativas, ParadaRepository paradas, RutaRepository rutas) {
        this.cooperativas = cooperativas;
        this.paradas = paradas;
        this.rutas = rutas;
    }

    @GetMapping("/cooperativas")
    public List<CooperativaDto> cooperativas() {
        return cooperativas.findByActivaTrueOrderByNombre().stream().map(CooperativaDto::de).toList();
    }

    @GetMapping("/paradas")
    public List<ParadaDto> paradas(@RequestParam(defaultValue = "") String q) {
        return paradas.buscar(q.trim()).stream().map(ParadaDto::de).toList();
    }

    /** Paradas cerca del usuario, para "¿dónde tomo el bus?". */
    @GetMapping("/paradas/cercanas")
    public List<ParadaDto> cercanas(@RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
                                    @RequestParam @DecimalMin("-180") @DecimalMax("180") double lon,
                                    @RequestParam(defaultValue = "5") @DecimalMin("0.1") @DecimalMax("50") double radioKm) {
        return paradas.cercanas(lat, lon, radioKm * 1000).stream().map(ParadaDto::de).toList();
    }

    @GetMapping("/rutas")
    public List<RutaResumenDto> rutas() {
        return rutas.findByActivaTrueOrderByNombre().stream().map(RutaResumenDto::de).toList();
    }

    @GetMapping("/rutas/{id}")
    public RutaDetalleDto ruta(@PathVariable Long id) {
        return RutaDetalleDto.de(rutas.findById(id).orElseThrow(() -> new NoEncontradoException("Ruta", id)));
    }
}
