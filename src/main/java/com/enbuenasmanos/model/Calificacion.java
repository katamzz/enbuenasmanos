package com.enbuenasmanos.model;

import com.enbuenasmanos.excepcion.ReglaNegocioException;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Sprint 3 · HU-16 / RN-08: la familia califica de 1 a 5 al cuidador, una vez por turno finalizado. */
@Entity
@Table(name = "calificaciones")
public class Calificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "turno_id", unique = true)
    private Turno turno;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuidador_id")
    private CuidadorPerfil cuidador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "familiar_id")
    private Usuario familiar;

    @Column(nullable = false)
    private int puntaje;

    @Column(length = 300)
    private String comentario;

    @Column(name = "creada_en", nullable = false)
    private LocalDateTime creadaEn;

    protected Calificacion() { }

    /** Valida las reglas de RN-08 (el "una sola vez" lo revisa quien llama con la base). */
    public static Calificacion de(Turno t, Usuario familiar, Integer puntaje, String comentario, LocalDateTime ahora) {
        if (t.getEstado() != EstadoTurno.FINALIZADO || t.getCuidador() == null) {
            throw new ReglaNegocioException("Solo se califica un turno finalizado.");
        }
        if (puntaje == null || puntaje < 1 || puntaje > 5) {
            throw new ReglaNegocioException("Elige de 1 a 5 estrellas.");
        }
        String c = comentario == null || comentario.isBlank() ? null : comentario.trim();
        if (c != null && c.length() > 300) throw new ReglaNegocioException("El comentario tiene máximo 300 caracteres.");
        if (puntaje < 3 && c == null) {
            throw new ReglaNegocioException("Con menos de 3 estrellas cuéntanos qué pasó para poder revisarlo.");
        }
        Calificacion cal = new Calificacion();
        cal.turno = t;
        cal.cuidador = t.getCuidador();
        cal.familiar = familiar;
        cal.puntaje = puntaje;
        cal.comentario = c;
        cal.creadaEn = ahora;
        return cal;
    }

    public Long getId() { return id; }
    public Turno getTurno() { return turno; }
    public CuidadorPerfil getCuidador() { return cuidador; }
    public Usuario getFamiliar() { return familiar; }
    public int getPuntaje() { return puntaje; }
    public String getComentario() { return comentario; }
    public LocalDateTime getCreadaEn() { return creadaEn; }
}
