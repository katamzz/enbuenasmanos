package com.enbuenasmanos.model;

import com.enbuenasmanos.excepcion.ReglaNegocioException;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Duration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Turno de cuidado de un adulto mayor (HU-08 a HU-13). */
@Entity
@Table(name = "turnos")
public class Turno {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es-CO"));
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "adulto_mayor_id")
    private AdultoMayor adultoMayor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitado_por_id")
    private Usuario solicitadoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuidador_id")
    private CuidadorPerfil cuidador;

    @Column(nullable = false)
    private LocalDateTime inicio;

    @Column(nullable = false)
    private LocalDateTime fin;

    @Column(nullable = false)
    private int duracionHoras;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoTurno estado = EstadoTurno.SOLICITADO;

    @Column(length = 500)
    private String indicaciones;

    @Column(nullable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    private LocalDateTime asignadoEn;

    @Column(length = 120)
    private String asignadoPor;

    private LocalDateTime confirmadoEn;
    private LocalDateTime llegadaEn;
    private LocalDateTime salidaEn;
    private LocalDateTime canceladoEn;

    @Column(length = 300)
    private String motivoCancelacion;

    @Column(nullable = false)
    private boolean cancelacionConCosto;

    /** Sprint 3: valor del turno según la tarifa vigente cuando se pidió. */
    private BigDecimal valor;

    /** Texto corto para listas: "lun 24 de noviembre · 08:00 a 16:00". */
    public String getHorario() {
        String dia = inicio.format(DIA);
        dia = dia.substring(0, 1).toUpperCase() + dia.substring(1);
        return dia + " · " + inicio.format(HORA) + " a " + fin.format(HORA);
    }

    public boolean isEnCurso() { return estado == EstadoTurno.EN_CURSO; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public AdultoMayor getAdultoMayor() { return adultoMayor; }
    public void setAdultoMayor(AdultoMayor adultoMayor) { this.adultoMayor = adultoMayor; }
    public Usuario getSolicitadoPor() { return solicitadoPor; }
    public void setSolicitadoPor(Usuario solicitadoPor) { this.solicitadoPor = solicitadoPor; }
    public CuidadorPerfil getCuidador() { return cuidador; }
    public void setCuidador(CuidadorPerfil cuidador) { this.cuidador = cuidador; }
    public LocalDateTime getInicio() { return inicio; }
    public void setInicio(LocalDateTime inicio) { this.inicio = inicio; }
    public LocalDateTime getFin() { return fin; }
    public void setFin(LocalDateTime fin) { this.fin = fin; }
    public int getDuracionHoras() { return duracionHoras; }
    public void setDuracionHoras(int duracionHoras) { this.duracionHoras = duracionHoras; }
    public EstadoTurno getEstado() { return estado; }
    public void setEstado(EstadoTurno estado) { this.estado = estado; }
    public String getIndicaciones() { return indicaciones; }
    public void setIndicaciones(String indicaciones) { this.indicaciones = indicaciones; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
    public LocalDateTime getAsignadoEn() { return asignadoEn; }
    public void setAsignadoEn(LocalDateTime asignadoEn) { this.asignadoEn = asignadoEn; }
    public String getAsignadoPor() { return asignadoPor; }
    public void setAsignadoPor(String asignadoPor) { this.asignadoPor = asignadoPor; }
    public LocalDateTime getConfirmadoEn() { return confirmadoEn; }
    public void setConfirmadoEn(LocalDateTime confirmadoEn) { this.confirmadoEn = confirmadoEn; }
    public LocalDateTime getLlegadaEn() { return llegadaEn; }
    public void setLlegadaEn(LocalDateTime llegadaEn) { this.llegadaEn = llegadaEn; }
    public LocalDateTime getSalidaEn() { return salidaEn; }
    public void setSalidaEn(LocalDateTime salidaEn) { this.salidaEn = salidaEn; }
    public LocalDateTime getCanceladoEn() { return canceladoEn; }
    public void setCanceladoEn(LocalDateTime canceladoEn) { this.canceladoEn = canceladoEn; }
    public String getMotivoCancelacion() { return motivoCancelacion; }
    public void setMotivoCancelacion(String motivoCancelacion) { this.motivoCancelacion = motivoCancelacion; }
    public boolean isCancelacionConCosto() { return cancelacionConCosto; }
    public void setCancelacionConCosto(boolean cancelacionConCosto) { this.cancelacionConCosto = cancelacionConCosto; }

    // =====================================================================
    //  Reglas del turno
    // =====================================================================

    /** RN-02: duraciones permitidas. */
    public static final java.util.Set<Integer> DURACIONES = java.util.Set.of(4, 8, 12);

    /** HU-08: crea la solicitud validando duración y anticipación mínima. */
    public static Turno solicitar(AdultoMayor adulto, Usuario familiar, LocalDateTime inicio, int duracionHoras,
                                  String indicaciones, LocalDateTime ahora, int anticipacionMinimaHoras) {
        if (!DURACIONES.contains(duracionHoras)) {
            throw new ReglaNegocioException("El turno debe ser de 4, 8 o 12 horas.");
        }
        if (inicio == null) {
            throw new ReglaNegocioException("Indica la fecha y la hora de inicio.");
        }
        if (inicio.isBefore(ahora.plusHours(anticipacionMinimaHoras))) {
            throw new ReglaNegocioException("El turno se debe pedir con al menos "
                    + anticipacionMinimaHoras + " horas de anticipación.");
        }
        Turno t = new Turno();
        t.setAdultoMayor(adulto);
        t.setSolicitadoPor(familiar);
        t.setInicio(inicio.withSecond(0).withNano(0));
        t.setFin(t.getInicio().plusHours(duracionHoras));
        t.setDuracionHoras(duracionHoras);
        t.setIndicaciones(indicaciones == null || indicaciones.isBlank() ? null : indicaciones.trim());
        t.setCreadoEn(ahora);
        return t;
    }

    /** RN-09: true si todavía se puede cancelar sin costo. */
    public boolean cancelacionSinCosto(LocalDateTime ahora, int horasSinCosto) {
        return Duration.between(ahora, inicio).toHours() >= horasSinCosto;
    }

    /** HU-13: cancela antes de iniciar; marca si la cancelación tiene costo. */
    public void cancelar(LocalDateTime ahora, int horasSinCosto, String motivo) {
        if (!estado.isCancelable()) {
            throw new ReglaNegocioException("Este turno ya no se puede cancelar porque está "
                    + estado.getNombre().toLowerCase() + ".");
        }
        if (!ahora.isBefore(inicio)) {
            throw new ReglaNegocioException("El turno ya empezó; no se puede cancelar.");
        }
        cancelacionConCosto = !cancelacionSinCosto(ahora, horasSinCosto);
        estado = EstadoTurno.CANCELADO;
        canceladoEn = ahora;
        motivoCancelacion = motivo == null || motivo.isBlank() ? "Sin motivo" : motivo.trim();
    }

    /** HU-09 / RN-01: asigna un cuidador verificado. Los choques (RN-02) los revisa quien llama. */
    public void asignar(CuidadorPerfil c, String coordinador, LocalDateTime ahora) {
        if (estado != EstadoTurno.SOLICITADO && estado != EstadoTurno.ASIGNADO) {
            throw new ReglaNegocioException("Solo se asignan turnos solicitados o sin confirmar.");
        }
        if (!ahora.isBefore(inicio)) {
            throw new ReglaNegocioException("El turno ya debió empezar; no se puede asignar.");
        }
        if (c.getEstado() != EstadoCuidador.VERIFICADO) {
            throw new ReglaNegocioException("Solo se asignan cuidadores verificados (RN-01).");
        }
        cuidador = c;
        estado = EstadoTurno.ASIGNADO;
        asignadoEn = ahora;
        asignadoPor = coordinador;
        confirmadoEn = null;
    }

    /** HU-10: el cuidador confirma el turno asignado. */
    public void confirmar(LocalDateTime ahora) {
        exigir(EstadoTurno.ASIGNADO, "Solo puedes confirmar un turno asignado.");
        estado = EstadoTurno.CONFIRMADO;
        confirmadoEn = ahora;
    }

    /** true si ya se puede registrar la llegada (desde unos minutos antes del inicio y antes del fin). */
    public boolean puedeLlegar(LocalDateTime ahora, int minutosAntes) {
        return estado == EstadoTurno.CONFIRMADO
                && !ahora.isBefore(inicio.minusMinutes(minutosAntes))
                && ahora.isBefore(fin);
    }

    /** HU-10: llegada → EN_CURSO. */
    public void registrarLlegada(LocalDateTime ahora, int minutosAntes) {
        exigir(EstadoTurno.CONFIRMADO, "Primero confirma el turno.");
        if (!puedeLlegar(ahora, minutosAntes)) {
            throw new ReglaNegocioException("La llegada se registra desde " + minutosAntes
                    + " minutos antes del inicio y hasta la hora de fin del turno.");
        }
        estado = EstadoTurno.EN_CURSO;
        llegadaEn = ahora;
    }

    /** HU-10: salida → FINALIZADO. */
    public void registrarSalida(LocalDateTime ahora) {
        exigir(EstadoTurno.EN_CURSO, "Solo puedes registrar la salida de un turno en curso.");
        estado = EstadoTurno.FINALIZADO;
        salidaEn = ahora;
    }

    /** RN-04: solo el cuidador asignado escribe, y solo con el turno EN_CURSO. */
    public void exigirBitacoraAbierta(Usuario autor) {
        if (cuidador == null || !cuidador.getUsuario().getId().equals(autor.getId())) {
            throw new ReglaNegocioException("Solo el cuidador asignado puede escribir en esta bitácora.");
        }
        if (estado != EstadoTurno.EN_CURSO) {
            throw new ReglaNegocioException("Solo puedes escribir en la bitácora con el turno en curso: registra tu llegada primero (RN-04).");
        }
    }

    private void exigir(EstadoTurno esperado, String mensaje) {
        if (estado != esperado) throw new ReglaNegocioException(mensaje);
    }

    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
}
