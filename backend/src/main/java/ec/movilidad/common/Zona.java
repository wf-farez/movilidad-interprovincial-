package ec.movilidad.common;

import java.time.ZoneId;

public final class Zona {

    /** Las fechas que manda el usuario ("viajes del 20 de diciembre") son hora de Ecuador continental. */
    public static final ZoneId ECUADOR = ZoneId.of("America/Guayaquil");

    private Zona() {
    }
}
