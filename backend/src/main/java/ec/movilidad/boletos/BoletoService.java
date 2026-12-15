package ec.movilidad.boletos;

import ec.movilidad.boletos.BoletoDtos.CompraRequest;
import ec.movilidad.catalogo.ParadaEnRuta;
import ec.movilidad.common.ConflictoException;
import ec.movilidad.common.NoEncontradoException;
import ec.movilidad.feedback.Calificacion;
import ec.movilidad.feedback.CalificacionRepository;
import ec.movilidad.usuarios.UsuarioRepository;
import ec.movilidad.viajes.EstadoViaje;
import ec.movilidad.viajes.Viaje;
import ec.movilidad.viajes.ViajeService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class BoletoService {

    private final BoletoRepository boletos;
    private final ViajeService viajes;
    private final UsuarioRepository usuarios;
    private final CalificacionRepository calificaciones;

    public BoletoService(BoletoRepository boletos, ViajeService viajes, UsuarioRepository usuarios,
                        CalificacionRepository calificaciones) {
        this.boletos = boletos;
        this.viajes = viajes;
        this.usuarios = usuarios;
        this.calificaciones = calificaciones;
    }

    /**
     * Compra un asiento. La unicidad del asiento la garantiza un índice único parcial en la base
     * (viaje_id, asiento) WHERE estado <> 'CANCELADO', así que dos compras simultáneas no pueden ganar ambas.
     * El pago es simulado en esta versión: el boleto queda PAGADO.
     */
    @Transactional
    public Boleto comprar(Long pasajeroId, CompraRequest req) {
        Viaje viaje = viajes.obtener(req.viajeId());
        if (!viaje.admiteVentas()) {
            throw new ConflictoException("El viaje no admite ventas (" + viaje.getEstado().name().toLowerCase() + ")");
        }
        if (req.asiento() > viaje.getUnidad().getCapacidad()) {
            throw new IllegalArgumentException("La unidad tiene " + viaje.getUnidad().getCapacidad() + " asientos");
        }
        ParadaEnRuta subida = viaje.getRuta().paradaEnRuta(req.subidaId())
                .orElseThrow(() -> new IllegalArgumentException("La ruta no pasa por la parada de subida"));
        ParadaEnRuta bajada = viaje.getRuta().paradaEnRuta(req.bajadaId())
                .orElseThrow(() -> new IllegalArgumentException("La ruta no pasa por la parada de bajada"));
        if (subida.getOrden() >= bajada.getOrden()) {
            throw new IllegalArgumentException("La parada de bajada debe estar después de la de subida");
        }
        Boleto boleto = new Boleto(viaje, usuarios.getReferenceById(pasajeroId), req.asiento(),
                subida.getParada(), bajada.getParada(),
                bajada.getTarifaDesdeOrigen().subtract(subida.getTarifaDesdeOrigen()));
        try {
            return boletos.saveAndFlush(boleto);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException("El asiento " + req.asiento() + " ya está ocupado");
        }
    }

    @Transactional
    public Boleto cancelar(Long pasajeroId, Long boletoId) {
        Boleto b = propio(pasajeroId, boletoId);
        b.cancelar();
        return b;
    }

    @Transactional
    public void calificar(Long pasajeroId, Long boletoId, short estrellas, String comentario) {
        Boleto b = propio(pasajeroId, boletoId);
        if (b.getViaje().getEstado() != EstadoViaje.FINALIZADO && b.getEstado() != EstadoBoleto.USADO) {
            throw new ConflictoException("Solo puedes calificar un viaje que ya hiciste");
        }
        if (calificaciones.existsByBoletoId(boletoId)) {
            throw new ConflictoException("Ya calificaste este viaje");
        }
        calificaciones.save(new Calificacion(b, estrellas, comentario));
    }

    /** El conductor escanea el QR al subir el pasajero. */
    @Transactional
    public Boleto validarAbordaje(Long conductorId, UUID codigo) {
        Boleto b = boletos.findByCodigo(codigo).orElseThrow(() -> new NoEncontradoException("Boleto", codigo));
        Viaje v = b.getViaje();
        if (v.getConductor() == null || !v.getConductor().getId().equals(conductorId)) {
            throw new ConflictoException("El boleto es de otro viaje");
        }
        b.marcarUsado();
        return b;
    }

    private Boleto propio(Long pasajeroId, Long boletoId) {
        Boleto b = boletos.findById(boletoId).orElseThrow(() -> new NoEncontradoException("Boleto", boletoId));
        if (!b.getPasajero().getId().equals(pasajeroId)) {
            throw new AccessDeniedException("No es tu boleto");
        }
        return b;
    }
}
