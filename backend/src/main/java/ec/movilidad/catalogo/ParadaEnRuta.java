package ec.movilidad.catalogo;

import jakarta.persistence.*;

import java.math.BigDecimal;

/** Una parada dentro de una ruta, con tiempo y tarifa acumulados desde el origen. */
@Embeddable
public class ParadaEnRuta {

    @Column(nullable = false)
    private int orden;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parada_id")
    private Parada parada;

    @Column(name = "minutos_desde_origen", nullable = false)
    private int minutosDesdeOrigen;

    @Column(name = "tarifa_desde_origen", nullable = false)
    private BigDecimal tarifaDesdeOrigen;

    protected ParadaEnRuta() {
    }

    public ParadaEnRuta(int orden, Parada parada, int minutosDesdeOrigen, BigDecimal tarifaDesdeOrigen) {
        this.orden = orden;
        this.parada = parada;
        this.minutosDesdeOrigen = minutosDesdeOrigen;
        this.tarifaDesdeOrigen = tarifaDesdeOrigen;
    }

    public int getOrden() { return orden; }
    public Parada getParada() { return parada; }
    public int getMinutosDesdeOrigen() { return minutosDesdeOrigen; }
    public BigDecimal getTarifaDesdeOrigen() { return tarifaDesdeOrigen; }
}
