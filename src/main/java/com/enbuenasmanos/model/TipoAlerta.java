package com.enbuenasmanos.model;

/** Sprint 3: por qué se generó una alerta. */
public enum TipoAlerta {
    MEDICAMENTO_OMITIDO("Dosis sin registrar", "bi-capsule"),
    NOVEDAD_URGENTE("Novedad urgente", "bi-exclamation-octagon");

    private final String nombre;
    private final String icono;

    TipoAlerta(String nombre, String icono) {
        this.nombre = nombre;
        this.icono = icono;
    }

    public String getNombre() { return nombre; }
    public String getIcono() { return icono; }
}
