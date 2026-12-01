package com.enbuenasmanos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling   // Sprint 3: revisión periódica de las dosis (RN-05)
public class EnBuenasManosApplication {

    public static void main(String[] args) {
        // Todas las horas (turnos, llegada, bitácora) se manejan en hora de Colombia
        TimeZone.setDefault(TimeZone.getTimeZone("America/Bogota"));
        SpringApplication.run(EnBuenasManosApplication.class, args);
    }
}
