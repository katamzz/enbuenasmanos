package com.enbuenasmanos.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

/** Ficha del adulto mayor (HU-04). La familia la abre con su PIN; el cuidador solo durante su turno (RN-10). */
@Entity
@Table(name = "adultos_mayores")
public class AdultoMayor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Escribe el nombre completo")
    @Size(max = 80)
    @Column(nullable = false, length = 80)
    private String nombre;

    @NotBlank(message = "Escribe el número de documento")
    @Pattern(regexp = "\\d{5,12}", message = "Solo números, entre 5 y 12 dígitos")
    @Column(nullable = false, length = 12)
    private String documento;

    @NotNull(message = "Indica la fecha de nacimiento")
    @Past(message = "La fecha debe ser anterior a hoy")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaNacimiento;

    @NotBlank(message = "Escribe la dirección donde se presta el cuidado")
    @Size(max = 150)
    private String direccion;

    @Size(max = 1000)
    @Column(length = 1000)
    private String condiciones;

    @Size(max = 500)
    @Column(length = 500)
    private String alergias;

    @NotBlank(message = "Escribe el nombre del contacto de emergencia")
    @Size(max = 80)
    private String contactoNombre;

    @NotBlank(message = "Escribe el parentesco")
    @Size(max = 30)
    private String contactoParentesco;

    @NotBlank(message = "Escribe el teléfono de emergencia")
    @Pattern(regexp = "\\d{7,10}", message = "Solo números, entre 7 y 10 dígitos")
    private String contactoTelefono;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "familiar_id")
    private Usuario familiar;

    @OneToMany(mappedBy = "adultoMayor", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("nombre ASC")
    private List<Medicamento> medicamentos = new ArrayList<>();

    /** PIN de la ficha cifrado con BCrypt. Nunca se guarda el PIN en texto plano. */
    @Column(length = 100)
    private String pinHash;

    @Column(nullable = false)
    private int pinIntentos;

    private LocalDateTime pinBloqueadoHasta;

    /** Solo para el formulario de creación: el PIN y su confirmación no se guardan así. */
    @Transient
    private String pin;

    @Transient
    private String pinConfirmacion;

    public boolean isTienePin() { return pinHash != null; }

    /** Revisa que el PIN tenga de 4 a 6 números y que la confirmación coincida. Devuelve el error o null. */
    public static String validarPin(String pin, String confirmacion) {
        if (pin == null || !pin.matches("\\d{4,6}")) return "El PIN debe tener de 4 a 6 números.";
        if (!pin.equals(confirmacion)) return "Los dos PIN no coinciden.";
        if (pin.chars().distinct().count() == 1) return "Usa un PIN menos obvio (no todos los números iguales).";
        return null;
    }

    public int getEdad() {
        return fechaNacimiento == null ? 0 : Period.between(fechaNacimiento, LocalDate.now()).getYears();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }
    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getCondiciones() { return condiciones; }
    public void setCondiciones(String condiciones) { this.condiciones = condiciones; }
    public String getAlergias() { return alergias; }
    public void setAlergias(String alergias) { this.alergias = alergias; }
    public String getContactoNombre() { return contactoNombre; }
    public void setContactoNombre(String contactoNombre) { this.contactoNombre = contactoNombre; }
    public String getContactoParentesco() { return contactoParentesco; }
    public void setContactoParentesco(String contactoParentesco) { this.contactoParentesco = contactoParentesco; }
    public String getContactoTelefono() { return contactoTelefono; }
    public void setContactoTelefono(String contactoTelefono) { this.contactoTelefono = contactoTelefono; }
    public Usuario getFamiliar() { return familiar; }
    public void setFamiliar(Usuario familiar) { this.familiar = familiar; }
    public String getPinHash() { return pinHash; }
    public void setPinHash(String pinHash) { this.pinHash = pinHash; }
    public int getPinIntentos() { return pinIntentos; }
    public void setPinIntentos(int pinIntentos) { this.pinIntentos = pinIntentos; }
    public LocalDateTime getPinBloqueadoHasta() { return pinBloqueadoHasta; }
    public void setPinBloqueadoHasta(LocalDateTime pinBloqueadoHasta) { this.pinBloqueadoHasta = pinBloqueadoHasta; }
    public String getPin() { return pin; }
    public void setPin(String pin) { this.pin = pin; }
    public String getPinConfirmacion() { return pinConfirmacion; }
    public void setPinConfirmacion(String pinConfirmacion) { this.pinConfirmacion = pinConfirmacion; }
    public List<Medicamento> getMedicamentos() { return medicamentos; }
    public void setMedicamentos(List<Medicamento> medicamentos) { this.medicamentos = medicamentos; }
}
