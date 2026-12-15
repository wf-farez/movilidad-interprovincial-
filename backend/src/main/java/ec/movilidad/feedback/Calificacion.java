package ec.movilidad.feedback;

import ec.movilidad.boletos.Boleto;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "calificacion")
public class Calificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "boleto_id", unique = true)
    private Boleto boleto;

    private short estrellas;

    @Column(columnDefinition = "text")
    private String comentario;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn = Instant.now();

    protected Calificacion() {
    }

    public Calificacion(Boleto boleto, short estrellas, String comentario) {
        this.boleto = boleto;
        this.estrellas = estrellas;
        this.comentario = comentario;
    }

    public Long getId() { return id; }
    public short getEstrellas() { return estrellas; }
    public String getComentario() { return comentario; }
}
