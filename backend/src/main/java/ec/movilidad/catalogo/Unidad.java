package ec.movilidad.catalogo;

import jakarta.persistence.*;

@Entity
@Table(name = "unidad")
public class Unidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cooperativa_id")
    private Cooperativa cooperativa;

    private int numero;

    @Column(nullable = false, unique = true)
    private String placa;

    private int capacidad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoUnidad estado = EstadoUnidad.ACTIVA;

    protected Unidad() {
    }

    public Unidad(Cooperativa cooperativa, int numero, String placa, int capacidad) {
        this.cooperativa = cooperativa;
        this.numero = numero;
        this.placa = placa.toUpperCase();
        this.capacidad = capacidad;
    }

    public Long getId() { return id; }
    public Cooperativa getCooperativa() { return cooperativa; }
    public int getNumero() { return numero; }
    public void setNumero(int numero) { this.numero = numero; }
    public String getPlaca() { return placa; }
    public void setPlaca(String placa) { this.placa = placa.toUpperCase(); }
    public int getCapacidad() { return capacidad; }
    public void setCapacidad(int capacidad) { this.capacidad = capacidad; }
    public EstadoUnidad getEstado() { return estado; }
    public void setEstado(EstadoUnidad estado) { this.estado = estado; }
}
