package ec.movilidad.boletos;

import ec.movilidad.catalogo.Parada;
import ec.movilidad.common.ConflictoException;
import ec.movilidad.usuarios.Usuario;
import ec.movilidad.viajes.EstadoViaje;
import ec.movilidad.viajes.Viaje;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "boleto")
public class Boleto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Código público del boleto; es lo que va en el QR. */
    @Column(nullable = false, unique = true)
    private UUID codigo = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "viaje_id")
    private Viaje viaje;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pasajero_id")
    private Usuario pasajero;

    private int asiento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parada_subida_id")
    private Parada subida;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parada_bajada_id")
    private Parada bajada;

    @Column(nullable = false)
    private BigDecimal precio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoBoleto estado = EstadoBoleto.PAGADO;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn = Instant.now();

    protected Boleto() {
    }

    public Boleto(Viaje viaje, Usuario pasajero, int asiento, Parada subida, Parada bajada, BigDecimal precio) {
        this.viaje = viaje;
        this.pasajero = pasajero;
        this.asiento = asiento;
        this.subida = subida;
        this.bajada = bajada;
        this.precio = precio;
    }

    public void cancelar() {
        if (estado == EstadoBoleto.USADO || estado == EstadoBoleto.CANCELADO) {
            throw new ConflictoException("El boleto ya fue " + estado.name().toLowerCase());
        }
        if (viaje.getEstado() != EstadoViaje.PROGRAMADO) {
            throw new ConflictoException("Solo se puede cancelar antes de la salida");
        }
        estado = EstadoBoleto.CANCELADO;
    }

    /** El conductor valida el QR al subir. */
    public void marcarUsado() {
        if (estado != EstadoBoleto.PAGADO && estado != EstadoBoleto.RESERVADO) {
            throw new ConflictoException("Boleto no válido: " + estado.name().toLowerCase());
        }
        estado = EstadoBoleto.USADO;
    }

    public Long getId() { return id; }
    public UUID getCodigo() { return codigo; }
    public Viaje getViaje() { return viaje; }
    public Usuario getPasajero() { return pasajero; }
    public int getAsiento() { return asiento; }
    public Parada getSubida() { return subida; }
    public Parada getBajada() { return bajada; }
    public BigDecimal getPrecio() { return precio; }
    public EstadoBoleto getEstado() { return estado; }
    public Instant getCreadoEn() { return creadoEn; }
}
