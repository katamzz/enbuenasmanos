package com.enbuenasmanos.model;

import jakarta.persistence.*;

/** Una experiencia laboral o un estudio de la hoja de vida del cuidador. */
@Entity
@Table(name = "hoja_vida_items")
public class HojaVidaItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuidador_id")
    private CuidadorPerfil cuidador;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoItemHojaVida tipo;

    /** Cargo o título obtenido. */
    @Column(nullable = false, length = 120)
    private String titulo;

    /** Empresa, familia o institución. */
    @Column(length = 120)
    private String lugar;

    @Column(nullable = false)
    private Integer anioInicio;

    /** Vacío si todavía trabaja o estudia ahí. */
    private Integer anioFin;

    @Column(length = 400)
    private String descripcion;

    public String getPeriodo() {
        if (anioFin == null) return anioInicio + " – actual";
        return anioInicio.equals(anioFin) ? String.valueOf(anioInicio) : anioInicio + " – " + anioFin;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public CuidadorPerfil getCuidador() { return cuidador; }
    public void setCuidador(CuidadorPerfil cuidador) { this.cuidador = cuidador; }
    public TipoItemHojaVida getTipo() { return tipo; }
    public void setTipo(TipoItemHojaVida tipo) { this.tipo = tipo; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getLugar() { return lugar; }
    public void setLugar(String lugar) { this.lugar = lugar; }
    public Integer getAnioInicio() { return anioInicio; }
    public void setAnioInicio(Integer anioInicio) { this.anioInicio = anioInicio; }
    public Integer getAnioFin() { return anioFin; }
    public void setAnioFin(Integer anioFin) { this.anioFin = anioFin; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
}
