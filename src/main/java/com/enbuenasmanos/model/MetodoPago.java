package com.enbuenasmanos.model;

/** RN-09: el turno se paga por Nequi o en efectivo. */
public enum MetodoPago {
    NEQUI("Nequi"), EFECTIVO("Efectivo");

    private final String nombre;
    MetodoPago(String nombre) { this.nombre = nombre; }
    public String getNombre() { return nombre; }
}
