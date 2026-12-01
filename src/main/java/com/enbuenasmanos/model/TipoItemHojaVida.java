package com.enbuenasmanos.model;

/** Secciones de la hoja de vida del cuidador. */
public enum TipoItemHojaVida {
    EXPERIENCIA("Experiencia laboral"),
    ESTUDIO("Formación académica");

    private final String nombre;

    TipoItemHojaVida(String nombre) { this.nombre = nombre; }

    public String getNombre() { return nombre; }
}
