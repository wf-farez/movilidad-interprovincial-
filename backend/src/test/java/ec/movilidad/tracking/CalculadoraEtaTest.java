package ec.movilidad.tracking;

import ec.movilidad.tracking.CalculadoraEta.ParadaTramo;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class CalculadoraEtaTest {

    private final List<ParadaTramo> ruta = List.of(
            new ParadaTramo(1L, "A", 0.0, 0),
            new ParadaTramo(2L, "B", 0.5, 60),
            new ParadaTramo(3L, "C", 1.0, 90));

    @Test
    void interpolaDentroDelTramo() {
        var est = CalculadoraEta.estimar(ruta, 0.25);
        assertThat(est.minutosProgramadosEnPunto()).isCloseTo(30, within(0.01));
        assertThat(est.pendientes()).extracting(ParadaTramo::nombre).containsExactly("B", "C");
    }

    @Test
    void enUnaParadaNoLaAnunciaComoPendiente() {
        var est = CalculadoraEta.estimar(ruta, 0.5);
        assertThat(est.minutosProgramadosEnPunto()).isCloseTo(60, within(0.01));
        assertThat(est.pendientes()).extracting(ParadaTramo::nombre).containsExactly("C");
    }

    @Test
    void limitaElAvanceFueraDeRango() {
        assertThat(CalculadoraEta.estimar(ruta, -0.2).minutosProgramadosEnPunto()).isZero();
        var alFinal = CalculadoraEta.estimar(ruta, 1.3);
        assertThat(alFinal.minutosProgramadosEnPunto()).isCloseTo(90, within(0.01));
        assertThat(alFinal.pendientes()).isEmpty();
    }

    @Test
    void rutaSinParadas() {
        assertThat(CalculadoraEta.estimar(List.of(), 0.5).pendientes()).isEmpty();
    }
}
