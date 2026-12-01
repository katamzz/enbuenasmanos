package com.enbuenasmanos.model;

/** Tipos de entrada de la bitácora (HU-11). */
public enum TipoEntrada {
    MEDICAMENTO("Medicamento", "bi-capsule"),
    COMIDA("Comida", "bi-cup-hot"),
    ANIMO("Estado de ánimo", "bi-emoji-smile"),
    NOVEDAD("Novedad", "bi-exclamation-diamond");

    private final String nombre;
    private final String icono;

    TipoEntrada(String nombre, String icono) {
        this.nombre = nombre;
        this.icono = icono;
    }

    public String getNombre() { return nombre; }
    public String getIcono() { return icono; }
}
