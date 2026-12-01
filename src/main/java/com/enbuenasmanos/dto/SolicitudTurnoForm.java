package com.enbuenasmanos.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

/** Formulario con el que la familia pide un turno (HU-08). */
public class SolicitudTurnoForm {

    @NotNull(message = "Elige a quién se va a cuidar")
    private Long adultoId;

    @NotNull(message = "Elige el día")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotNull(message = "Elige la hora de inicio")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime hora;

    @NotNull(message = "Elige la duración")
    private Integer duracionHoras = 8;

    @Size(max = 500, message = "Máximo 500 caracteres")
    private String indicaciones;

    public Long getAdultoId() { return adultoId; }
    public void setAdultoId(Long adultoId) { this.adultoId = adultoId; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public LocalTime getHora() { return hora; }
    public void setHora(LocalTime hora) { this.hora = hora; }
    public Integer getDuracionHoras() { return duracionHoras; }
    public void setDuracionHoras(Integer duracionHoras) { this.duracionHoras = duracionHoras; }
    public String getIndicaciones() { return indicaciones; }
    public void setIndicaciones(String indicaciones) { this.indicaciones = indicaciones; }
}
