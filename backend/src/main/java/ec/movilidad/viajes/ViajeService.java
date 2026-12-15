package ec.movilidad.viajes;

import ec.movilidad.boletos.BoletoRepository;
import ec.movilidad.catalogo.CatalogoDtos.CooperativaDto;
import ec.movilidad.catalogo.ParadaEnRuta;
import ec.movilidad.common.NoEncontradoException;
import ec.movilidad.common.Zona;
import ec.movilidad.viajes.ViajeDtos.AsientosDto;
import ec.movilidad.viajes.ViajeDtos.ResultadoBusquedaDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ViajeService {

    private final ViajeRepository viajes;
    private final BoletoRepository boletos;

    public ViajeService(ViajeRepository viajes, BoletoRepository boletos) {
        this.viajes = viajes;
        this.boletos = boletos;
    }

    public Viaje obtener(Long id) {
        return viajes.findById(id).orElseThrow(() -> new NoEncontradoException("Viaje", id));
    }

    /**
     * Viajes que llevan de una parada a otra en una fecha (hora de Ecuador).
     * Un bus Cuenca - Machala también sirve para ir de Girón a Santa Isabel.
     */
    public List<ResultadoBusquedaDto> buscar(Long origenId, Long destinoId, LocalDate fecha) {
        if (origenId.equals(destinoId)) {
            throw new IllegalArgumentException("El origen y el destino deben ser distintos");
        }
        // Se amplía la ventana hacia atrás porque un bus que salió ayer en la noche puede pasar hoy por el origen.
        Instant desde = fecha.atStartOfDay(Zona.ECUADOR).toInstant().minusSeconds(12 * 3600);
        Instant hasta = fecha.plusDays(1).atStartOfDay(Zona.ECUADOR).toInstant();
        List<Viaje> encontrados = viajes.buscar(origenId, destinoId, desde, hasta);
        Map<Long, Long> vendidos = vendidosPorViaje(encontrados);
        Instant inicioDia = fecha.atStartOfDay(Zona.ECUADOR).toInstant();

        return encontrados.stream().map(v -> {
            ParadaEnRuta o = v.getRuta().paradaEnRuta(origenId).orElseThrow();
            ParadaEnRuta d = v.getRuta().paradaEnRuta(destinoId).orElseThrow();
            Instant salidaOrigen = v.getSalida().plusSeconds(60L * (o.getMinutosDesdeOrigen() + v.getRetrasoMin()));
            Instant llegada = v.getSalida().plusSeconds(60L * (d.getMinutosDesdeOrigen() + v.getRetrasoMin()));
            int libres = v.getUnidad().getCapacidad() - vendidos.getOrDefault(v.getId(), 0L).intValue();
            return new ResultadoBusquedaDto(v.getId(), CooperativaDto.de(v.getRuta().getCooperativa()),
                    v.getRuta().getId(), v.getRuta().getNombre(), v.getUnidad().getNumero(),
                    salidaOrigen, llegada, v.getRetrasoMin(),
                    d.getTarifaDesdeOrigen().subtract(o.getTarifaDesdeOrigen()), Math.max(0, libres), v.getEstado());
        }).filter(r -> !r.salida().isBefore(inicioDia) && r.salida().isBefore(hasta)).toList();
    }

    public AsientosDto asientos(Long viajeId) {
        Viaje v = obtener(viajeId);
        return new AsientosDto(v.getUnidad().getCapacidad(), boletos.asientosOcupados(viajeId).stream().sorted().toList());
    }

    private Map<Long, Long> vendidosPorViaje(List<Viaje> lista) {
        Map<Long, Long> res = new HashMap<>();
        if (lista.isEmpty()) {
            return res;
        }
        for (Object[] fila : boletos.contarVendidos(lista.stream().map(Viaje::getId).toList())) {
            res.put((Long) fila[0], (Long) fila[1]);
        }
        return res;
    }
}
