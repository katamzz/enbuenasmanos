package com.enbuenasmanos.excepcion;

/** Se lanza cuando una acción incumple una regla de negocio; el mensaje se le muestra al usuario. */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
