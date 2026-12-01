package com.enbuenasmanos.dto;

import jakarta.validation.constraints.*;

/** Datos del formulario de registro (familiar o cuidador). */
public class RegistroForm {

    @NotBlank(message = "Escribe tu nombre completo")
    @Size(max = 80)
    private String nombre;

    @NotBlank(message = "Escribe tu correo")
    @Email(message = "El correo no es válido")
    @Size(max = 120)
    private String correo;

    @NotBlank(message = "Escribe tu celular")
    @Pattern(regexp = "3\\d{9}", message = "Escribe un celular de 10 dígitos que empiece por 3")
    private String celular;

    @NotBlank(message = "Escribe una contraseña")
    @Size(min = 8, max = 60, message = "La contraseña debe tener al menos 8 caracteres")
    private String password;

    @NotBlank(message = "Repite la contraseña")
    private String confirmacion;

    @AssertTrue(message = "Debes aceptar el tratamiento de datos para registrarte")
    private boolean aceptaDatos;

    public boolean passwordsCoinciden() {
        return password != null && password.equals(confirmacion);
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getCelular() { return celular; }
    public void setCelular(String celular) { this.celular = celular; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmacion() { return confirmacion; }
    public void setConfirmacion(String confirmacion) { this.confirmacion = confirmacion; }
    public boolean isAceptaDatos() { return aceptaDatos; }
    public void setAceptaDatos(boolean aceptaDatos) { this.aceptaDatos = aceptaDatos; }
}
