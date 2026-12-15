package ec.movilidad.catalogo;

import jakarta.persistence.*;
import org.locationtech.jts.geom.Point;

@Entity
@Table(name = "parada")
public class Parada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String ciudad;

    @Column(nullable = false)
    private String provincia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoParada tipo;

    @Column(nullable = false, columnDefinition = "geography(Point,4326)")
    private Point ubicacion;

    @Column(name = "osm_id")
    private Long osmId;

    protected Parada() {
    }

    public Parada(String nombre, String ciudad, String provincia, TipoParada tipo, Point ubicacion) {
        this.nombre = nombre;
        this.ciudad = ciudad;
        this.provincia = provincia;
        this.tipo = tipo;
        this.ubicacion = ubicacion;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
    public String getProvincia() { return provincia; }
    public void setProvincia(String provincia) { this.provincia = provincia; }
    public TipoParada getTipo() { return tipo; }
    public void setTipo(TipoParada tipo) { this.tipo = tipo; }
    public Point getUbicacion() { return ubicacion; }
    public void setUbicacion(Point ubicacion) { this.ubicacion = ubicacion; }
    public Long getOsmId() { return osmId; }
    public void setOsmId(Long osmId) { this.osmId = osmId; }
}
