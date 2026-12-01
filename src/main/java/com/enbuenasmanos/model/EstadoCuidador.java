package com.enbuenasmanos.model;

/** RN-01: solo un cuidador VERIFICADO puede recibir turnos. */
public enum EstadoCuidador {
    PENDIENTE("Pendiente de revisión"),
    VERIFICADO("Verificado"),
    RECHAZADO("Rechazado"),
    SUSPENDIDO("Suspendido");

    private final String nombre;

    EstadoCuidador(String nombre) { this.nombre = nombre; }

    public String getNombre() { return nombre; }
}
