package com.enbuenasmanos.model;

/** Roles con sesion. El Visitante es quien entra sin iniciar sesion. */
public enum Rol {
    ADMIN("Administrador"),
    COORDINADOR("Coordinador"),
    CUIDADOR("Cuidador"),
    FAMILIAR("Familiar");

    private final String nombre;

    Rol(String nombre) { this.nombre = nombre; }

    public String getNombre() { return nombre; }
}
