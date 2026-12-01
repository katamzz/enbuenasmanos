package com.enbuenasmanos.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, unique = true, length = 120)
    private String correo;

    @Column(length = 20)
    private String celular;

    /** Contrasena cifrada con BCrypt, nunca en texto plano. */
    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    private boolean activo = true;

    /** RN-10 / Ley 1581: consentimiento expreso para tratar datos sensibles. */
    private boolean consentimientoDatos;

    private LocalDateTime fechaConsentimiento;

    private LocalDateTime creadoEn = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getCelular() { return celular; }
    public void setCelular(String celular) { this.celular = celular; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public boolean isConsentimientoDatos() { return consentimientoDatos; }
    public void setConsentimientoDatos(boolean consentimientoDatos) { this.consentimientoDatos = consentimientoDatos; }
    public LocalDateTime getFechaConsentimiento() { return fechaConsentimiento; }
    public void setFechaConsentimiento(LocalDateTime fechaConsentimiento) { this.fechaConsentimiento = fechaConsentimiento; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }

    /** Crea la cuenta con la contraseña ya cifrada y el consentimiento de datos (Ley 1581). */
    public static Usuario nuevo(String nombre, String correo, String celular, String passwordCifrada, Rol rol,
                                java.time.LocalDateTime ahora) {
        Usuario u = new Usuario();
        u.nombre = nombre.trim();
        u.correo = correo.trim().toLowerCase();
        u.celular = celular == null ? null : celular.trim();
        u.password = passwordCifrada;
        u.rol = rol;
        u.consentimientoDatos = true;
        u.fechaConsentimiento = ahora;
        return u;
    }
}
