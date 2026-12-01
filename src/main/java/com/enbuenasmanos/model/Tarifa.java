package com.enbuenasmanos.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Sprint 3: tarifa por duración del turno (4, 8 o 12 horas). La ajusta el Administrador. */
@Entity
@Table(name = "tarifas")
public class Tarifa {

    @Id
    @Column(name = "duracion_horas")
    private Integer duracionHoras;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "actualizada_en")
    private LocalDateTime actualizadaEn;

    @Column(name = "actualizada_por", length = 120)
    private String actualizadaPor;

    public Integer getDuracionHoras() { return duracionHoras; }
    public void setDuracionHoras(Integer duracionHoras) { this.duracionHoras = duracionHoras; }
    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
    public LocalDateTime getActualizadaEn() { return actualizadaEn; }
    public void setActualizadaEn(LocalDateTime actualizadaEn) { this.actualizadaEn = actualizadaEn; }
    public String getActualizadaPor() { return actualizadaPor; }
    public void setActualizadaPor(String actualizadaPor) { this.actualizadaPor = actualizadaPor; }
}
