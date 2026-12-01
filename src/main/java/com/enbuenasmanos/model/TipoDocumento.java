package com.enbuenasmanos.model;

public enum TipoDocumento {
    CEDULA("Cédula"),
    CERTIFICADO("Certificado de formación"),
    REFERENCIA("Referencia");

    private final String nombre;

    TipoDocumento(String nombre) { this.nombre = nombre; }

    public String getNombre() { return nombre; }
}
