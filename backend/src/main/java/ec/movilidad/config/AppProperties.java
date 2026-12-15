package ec.movilidad.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, List<String> corsOrigins, Demo demo) {

    public record Jwt(String secret, Duration duracion, String emisor) {
    }

    /** Datos de demostración: usuarios y viajes de los próximos días. */
    public record Demo(boolean habilitado, String password) {
    }
}
