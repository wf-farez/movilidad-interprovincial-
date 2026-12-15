package ec.movilidad.feedback;

import ec.movilidad.catalogo.Cooperativa;
import ec.movilidad.catalogo.Ruta;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "comunicado")
public class Comunicado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cooperativa_id")
    private Cooperativa cooperativa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ruta_id")
    private Ruta ruta;

    @Column(nullable = false)
    private String titulo;

    @Column(nullable = false, columnDefinition = "text")
    private String contenido;

    @Column(name = "publicado_en", nullable = false)
    private Instant publicadoEn = Instant.now();

    @Column(name = "vigente_hasta")
    private Instant vigenteHasta;

    protected Comunicado() {
    }

    public Comunicado(Cooperativa cooperativa, Ruta ruta, String titulo, String contenido, Instant vigenteHasta) {
        this.cooperativa = cooperativa;
        this.ruta = ruta;
        this.titulo = titulo;
        this.contenido = contenido;
        this.vigenteHasta = vigenteHasta;
    }

    public Long getId() { return id; }
    public Cooperativa getCooperativa() { return cooperativa; }
    public Ruta getRuta() { return ruta; }
    public String getTitulo() { return titulo; }
    public String getContenido() { return contenido; }
    public Instant getPublicadoEn() { return publicadoEn; }
    public Instant getVigenteHasta() { return vigenteHasta; }
}
