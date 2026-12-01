package com.enbuenasmanos.model;

/** REPORTADO por la familia (Nequi) → VERIFICADO o RECHAZADO por el Coordinador. El efectivo queda VERIFICADO de una vez. */
public enum EstadoPago {
    REPORTADO("Por verificar"), VERIFICADO("Pagado"), RECHAZADO("Rechazado");

    private final String nombre;
    EstadoPago(String nombre) { this.nombre = nombre; }
    public String getNombre() { return nombre; }
}
