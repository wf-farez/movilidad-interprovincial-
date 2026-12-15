package ec.movilidad.tracking;

import ec.movilidad.viajes.Viaje;
import jakarta.persistence.*;
import org.locationtech.jts.geom.Point;

import java.time.Instant;

@Entity
@Table(name = "posicion_viaje")
public class PosicionViaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "viaje_id")
    private Viaje viaje;

    @Column(nullable = false, columnDefinition = "geography(Point,4326)")
    private Point ubicacion;

    @Column(name = "velocidad_kmh")
    private Float velocidadKmh;

    @Column(name = "registrado_en", nullable = false)
    private Instant registradoEn;

    protected PosicionViaje() {
    }

    public PosicionViaje(Viaje viaje, Point ubicacion, Float velocidadKmh, Instant registradoEn) {
        this.viaje = viaje;
        this.ubicacion = ubicacion;
        this.velocidadKmh = velocidadKmh;
        this.registradoEn = registradoEn;
    }

    public Long getId() { return id; }
    public Point getUbicacion() { return ubicacion; }
    public Float getVelocidadKmh() { return velocidadKmh; }
    public Instant getRegistradoEn() { return registradoEn; }
}
