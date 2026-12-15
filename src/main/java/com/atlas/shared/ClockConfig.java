package com.atlas.shared;

// importamos librerias
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Expone el reloj del sistema como un bean. Así las clases piden un Clock
 * en lugar de llamar a Instant.now(), y las pruebas pueden fijar la hora.
 */

@Configuration
public class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}