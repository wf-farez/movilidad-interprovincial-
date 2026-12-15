package ec.movilidad;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MovilidadApplication {

    public static void main(String[] args) {
        SpringApplication.run(MovilidadApplication.class, args);
    }
}
