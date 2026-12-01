package com.enbuenasmanos.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Registro de auditoria: quien hizo que y cuando. Nunca se borra. */
@Entity
@Table(name = "movimientos")
public class Movimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fecha = LocalDateTime.now();

    @Column(length = 120)
    private String actor;

    @Column(length = 60)
    private String accion;

    @Column(length = 300)
    private String detalle;

    public Movimiento() { }

    public Movimiento(String actor, String accion, String detalle) {
        this.actor = actor;
        this.accion = accion;
        this.detalle = detalle;
    }

    public Long getId() { return id; }
    public LocalDateTime getFecha() { return fecha; }
    public String getActor() { return actor; }
    public String getAccion() { return accion; }
    public String getDetalle() { return detalle; }
}
