package ec.movilidad.tracking;

import java.util.ArrayList;
import java.util.List;

/**
 * Estima horas de llegada a partir del avance del bus sobre el trazado.
 * <p>
 * Cada parada tiene su posición relativa en la línea (0 = origen, 1 = destino) y los minutos
 * programados desde el origen. Con el avance actual se interpolan los minutos "programados" que
 * corresponden a ese punto; la diferencia con los minutos reales transcurridos es el retraso,
 * y las paradas que faltan se estiman sumando el tiempo programado que queda.
 */
public final class CalculadoraEta {

    public record ParadaTramo(Long paradaId, String nombre, double fraccion, int minutosProgramados) {
    }

    public record Estimacion(double minutosProgramadosEnPunto, List<ParadaTramo> pendientes) {
    }

    private CalculadoraEta() {
    }

    /** @param paradas en orden de la ruta, con fracciones no decrecientes */
    public static Estimacion estimar(List<ParadaTramo> paradas, double avance) {
        if (paradas.isEmpty()) {
            return new Estimacion(0, List.of());
        }
        double f = Math.clamp(avance, 0.0, 1.0);
        double minutos = paradas.getLast().minutosProgramados();
        for (int i = 0; i < paradas.size() - 1; i++) {
            ParadaTramo a = paradas.get(i);
            ParadaTramo b = paradas.get(i + 1);
            if (f <= b.fraccion()) {
                double tramo = b.fraccion() - a.fraccion();
                double t = tramo <= 0 ? 1 : Math.clamp((f - a.fraccion()) / tramo, 0.0, 1.0);
                minutos = a.minutosProgramados() + t * (b.minutosProgramados() - a.minutosProgramados());
                break;
            }
        }
        if (f <= paradas.getFirst().fraccion()) {
            minutos = paradas.getFirst().minutosProgramados();
        }
        List<ParadaTramo> pendientes = new ArrayList<>();
        for (ParadaTramo p : paradas) {
            // Margen de ~1 % para no anunciar una parada en la que el bus ya está detenido.
            if (p.fraccion() > f + 0.01 || p.minutosProgramados() > minutos + 0.5) {
                pendientes.add(p);
            }
        }
        return new Estimacion(minutos, pendientes);
    }
}
