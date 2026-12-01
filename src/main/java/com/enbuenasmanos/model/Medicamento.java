package com.enbuenasmanos.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.util.Arrays;
import java.util.List;

/** Medicamento programado del adulto mayor (HU-05). */
@Entity
@Table(name = "medicamentos")
public class Medicamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Escribe el nombre del medicamento")
    @Size(max = 80)
    private String nombre;

    @NotBlank(message = "Escribe la dosis, por ejemplo 1 tableta de 50 mg")
    @Size(max = 60)
    private String dosis;

    /** Horas separadas por coma en formato 24 h, por ejemplo: 08:00, 14:00, 20:00 */
    @NotBlank(message = "Escribe al menos una hora")
    @Pattern(regexp = "^\\s*([01]\\d|2[0-3]):[0-5]\\d(\\s*,\\s*([01]\\d|2[0-3]):[0-5]\\d)*\\s*$",
             message = "Usa el formato 24 horas separado por comas, por ejemplo 08:00, 20:00")
    @Column(length = 120)
    private String horas;

    @Size(max = 200)
    private String indicaciones;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "adulto_mayor_id")
    private AdultoMayor adultoMayor;

    /** Devuelve las horas limpias y ordenadas, por ejemplo [08:00, 20:00]. */
    public List<String> getListaHoras() {
        if (horas == null || horas.isBlank()) return List.of();
        return Arrays.stream(horas.split(",")).map(String::trim).filter(h -> !h.isEmpty()).sorted().distinct().toList();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDosis() { return dosis; }
    public void setDosis(String dosis) { this.dosis = dosis; }
    public String getHoras() { return horas; }
    public void setHoras(String horas) { this.horas = horas; }
    public String getIndicaciones() { return indicaciones; }
    public void setIndicaciones(String indicaciones) { this.indicaciones = indicaciones; }
    public AdultoMayor getAdultoMayor() { return adultoMayor; }
    public void setAdultoMayor(AdultoMayor adultoMayor) { this.adultoMayor = adultoMayor; }

    /**
     * Sprint 3 (RN-05): horas exactas en que tocaba una dosis dentro de [desde, hasta].
     * Sirve para turnos que pasan de un día al siguiente.
     */
    public java.util.List<java.time.LocalDateTime> tomasEntre(java.time.LocalDateTime desde, java.time.LocalDateTime hasta) {
        java.util.List<java.time.LocalDateTime> tomas = new java.util.ArrayList<>();
        if (desde == null || hasta == null || hasta.isBefore(desde)) return tomas;
        for (java.time.LocalDate dia = desde.toLocalDate(); !dia.isAfter(hasta.toLocalDate()); dia = dia.plusDays(1)) {
            for (String h : getListaHoras()) {
                java.time.LocalDateTime toma = dia.atTime(java.time.LocalTime.parse(h));
                if (!toma.isBefore(desde) && !toma.isAfter(hasta)) tomas.add(toma);
            }
        }
        tomas.sort(null);
        return tomas;
    }
}
