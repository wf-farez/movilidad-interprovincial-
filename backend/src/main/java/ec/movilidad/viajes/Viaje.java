package ec.movilidad.viajes;

import ec.movilidad.catalogo.Ruta;
import ec.movilidad.catalogo.Unidad;
import ec.movilidad.common.ConflictoException;
import ec.movilidad.usuarios.Usuario;
import jakarta.persistence.*;
import org.locationtech.jts.geom.Point;

import java.time.Instant;

@Entity
@Table(name = "viaje")
public class Viaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ruta_id")
    private Ruta ruta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unidad_id")
    private Unidad unidad;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conductor_id")
    private Usuario conductor;

    @Column(nullable = false)
    private Instant salida;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoViaje estado = EstadoViaje.PROGRAMADO;

    @Column(name = "retraso_min")
    private int retrasoMin;

    @Column(name = "ultima_posicion", columnDefinition = "geography(Point,4326)")
    private Point ultimaPosicion;

    @Column(name = "ultima_posicion_en")
    private Instant ultimaPosicionEn;

    protected Viaje() {
    }

    public Viaje(Ruta ruta, Unidad unidad, Usuario conductor, Instant salida) {
        this.ruta = ruta;
        this.unidad = unidad;
        this.conductor = conductor;
        this.salida = salida;
    }

    public void iniciar() {
        if (estado != EstadoViaje.PROGRAMADO) {
            throw new ConflictoException("Solo se puede iniciar un viaje programado");
        }
        estado = EstadoViaje.EN_CURSO;
    }

    public void finalizar() {
        if (estado != EstadoViaje.EN_CURSO) {
            throw new ConflictoException("Solo se puede finalizar un viaje en curso");
        }
        estado = EstadoViaje.FINALIZADO;
    }

    public void cancelar() {
        if (estado == EstadoViaje.FINALIZADO) {
            throw new ConflictoException("El viaje ya finalizó");
        }
        estado = EstadoViaje.CANCELADO;
    }

    public void registrarPosicion(Point punto, Instant en) {
        if (estado != EstadoViaje.EN_CURSO) {
            throw new ConflictoException("El viaje no está en curso");
        }
        this.ultimaPosicion = punto;
        this.ultimaPosicionEn = en;
    }

    public boolean admiteVentas() {
        return estado == EstadoViaje.PROGRAMADO || estado == EstadoViaje.EN_CURSO;
    }

    public Long getId() { return id; }
    public Ruta getRuta() { return ruta; }
    public Unidad getUnidad() { return unidad; }
    public void setUnidad(Unidad unidad) { this.unidad = unidad; }
    public Usuario getConductor() { return conductor; }
    public void setConductor(Usuario conductor) { this.conductor = conductor; }
    public Instant getSalida() { return salida; }
    public void setSalida(Instant salida) { this.salida = salida; }
    public EstadoViaje getEstado() { return estado; }
    public int getRetrasoMin() { return retrasoMin; }
    public void setRetrasoMin(int retrasoMin) { this.retrasoMin = Math.max(0, retrasoMin); }
    public Point getUltimaPosicion() { return ultimaPosicion; }
    public Instant getUltimaPosicionEn() { return ultimaPosicionEn; }
}
