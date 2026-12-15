package ec.movilidad.catalogo;

import jakarta.persistence.*;
import org.locationtech.jts.geom.LineString;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Entity
@Table(name = "ruta")
public class Ruta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cooperativa_id")
    private Cooperativa cooperativa;

    @Column(nullable = false)
    private String codigo;

    @Column(nullable = false)
    private String nombre;

    @Column(columnDefinition = "geography(LineString,4326)")
    private LineString trazado;

    private boolean activa = true;

    @ElementCollection
    @CollectionTable(name = "ruta_parada", joinColumns = @JoinColumn(name = "ruta_id"))
    @OrderBy("orden")
    private List<ParadaEnRuta> paradas = new ArrayList<>();

    protected Ruta() {
    }

    public Ruta(Cooperativa cooperativa, String codigo, String nombre) {
        this.cooperativa = cooperativa;
        this.codigo = codigo;
        this.nombre = nombre;
    }

    /** Posición de una parada en la ruta, si la ruta pasa por ella. */
    public Optional<ParadaEnRuta> paradaEnRuta(Long paradaId) {
        return paradas.stream().filter(p -> p.getParada().getId().equals(paradaId)).findFirst();
    }

    public void reemplazarParadas(List<ParadaEnRuta> nuevas) {
        paradas.clear();
        paradas.addAll(nuevas);
    }

    public Long getId() { return id; }
    public Cooperativa getCooperativa() { return cooperativa; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public LineString getTrazado() { return trazado; }
    public void setTrazado(LineString trazado) { this.trazado = trazado; }
    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
    public List<ParadaEnRuta> getParadas() { return paradas; }
}
