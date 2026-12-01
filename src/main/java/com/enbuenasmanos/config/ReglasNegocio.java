package com.enbuenasmanos.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Valores de las reglas de negocio que el Product Owner puede ajustar
 * sin tocar el código. Se leen de application.properties (ebm.reglas.*).
 */
@ConfigurationProperties(prefix = "ebm.reglas")
public record ReglasNegocio(
        int descansoMinimoHoras,
        int cancelacionSinCostoHoras,
        int anticipacionMinimaHoras,
        int llegadaAnticipadaMinutos,
        int refrescoBitacoraSegundos,
        // ---- Sprint 3 ----
        int alertaMedicamentoMinutos,
        double calificacionMinima,
        int porcentajeCancelacion) {
}
