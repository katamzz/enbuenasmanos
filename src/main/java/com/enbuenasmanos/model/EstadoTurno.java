package com.enbuenasmanos.model;

import java.util.EnumSet;
import java.util.Set;

/** RN-03: SOLICITADO > ASIGNADO > CONFIRMADO > EN_CURSO > FINALIZADO, o CANCELADO antes de iniciar. */
public enum EstadoTurno {
    SOLICITADO("Solicitado"),
    ASIGNADO("Asignado"),
    CONFIRMADO("Confirmado"),
    EN_CURSO("En curso"),
    FINALIZADO("Finalizado"),
    CANCELADO("Cancelado");

    /** Estados que ocupan la agenda del cuidador (cuentan para cruces y descanso). */
    public static final Set<EstadoTurno> OCUPAN_AGENDA = EnumSet.of(ASIGNADO, CONFIRMADO, EN_CURSO, FINALIZADO);

    private final String nombre;

    EstadoTurno(String nombre) { this.nombre = nombre; }

    public String getNombre() { return nombre; }

    public boolean isCancelable() {
        return this == SOLICITADO || this == ASIGNADO || this == CONFIRMADO;
    }
}
