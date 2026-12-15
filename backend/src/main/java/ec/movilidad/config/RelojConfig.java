package ec.movilidad.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class RelojConfig {

    /** Inyectable para poder fijar la hora en los tests. */
    @Bean
    Clock reloj() {
        return Clock.systemUTC();
    }
}
