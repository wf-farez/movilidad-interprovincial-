package ec.movilidad.feedback;

import ec.movilidad.usuarios.Usuario;
import ec.movilidad.viajes.Viaje;
import jakarta.persistence.*;
import org.locationtech.jts.geom.Point;

import java.time.Instant;

@Entity
@Table(name = "reporte")
public class Reporte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "viaje_id")
    private Viaje viaje;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pasajero_id")
    private Usuario pasajero;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoReporte tipo;

    @Column(columnDefinition = "text")
    private String descripcion;

    @Column(columnDefinition = "geography(Point,4326)")
    private Point ubicacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoReporte estado = EstadoReporte.ABIERTO;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn = Instant.now();

    protected Reporte() {
    }

    public Reporte(Viaje viaje, Usuario pasajero, TipoReporte tipo, String descripcion, Point ubicacion) {
        this.viaje = viaje;
        this.pasajero = pasajero;
        this.tipo = tipo;
        this.descripcion = descripcion;
        this.ubicacion = ubicacion;
    }

    public Long getId() { return id; }
    public Viaje getViaje() { return viaje; }
    public Usuario getPasajero() { return pasajero; }
    public TipoReporte getTipo() { return tipo; }
    public String getDescripcion() { return descripcion; }
    public Point getUbicacion() { return ubicacion; }
    public EstadoReporte getEstado() { return estado; }
    public void setEstado(EstadoReporte estado) { this.estado = estado; }
    public Instant getCreadoEn() { return creadoEn; }
}
