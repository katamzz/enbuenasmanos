package com.enbuenasmanos.model;

import com.enbuenasmanos.excepcion.ReglaNegocioException;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Sprint 3 · HU-17 / RN-09: pago del turno por Nequi (la familia reporta la referencia
 * y el Coordinador la verifica) o en efectivo (lo registra el Coordinador).
 */
@Entity
@Table(name = "pagos")
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "turno_id", unique = true)
    private Turno turno;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MetodoPago metodo;

    @Column(length = 40)
    private String referencia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPago estado;

    @Column(name = "reportado_en")
    private LocalDateTime reportadoEn;

    @Column(name = "verificado_por", length = 120)
    private String verificadoPor;

    @Column(name = "verificado_en")
    private LocalDateTime verificadoEn;

    @Column(length = 300)
    private String observacion;

    /** Valor a pagar: el turno completo, o el porcentaje de cancelación si se canceló con costo. */
    public static BigDecimal valorACobrar(Turno t, int porcentajeCancelacion) {
        if (t.getValor() == null) return BigDecimal.ZERO;
        if (t.getEstado() == EstadoTurno.FINALIZADO) return t.getValor();
        if (t.getEstado() == EstadoTurno.CANCELADO && t.isCancelacionConCosto()) {
            return t.getValor().multiply(BigDecimal.valueOf(porcentajeCancelacion)).divide(BigDecimal.valueOf(100));
        }
        throw new ReglaNegocioException("Este turno todavía no se cobra.");
    }

    /** La familia reporta que pagó por Nequi; queda por verificar. */
    public void reportarNequi(Turno t, String ref, BigDecimal valor, LocalDateTime ahora) {
        String r = ref == null ? "" : ref.trim().toUpperCase();
        if (!r.matches("[A-Z0-9]{6,20}")) {
            throw new ReglaNegocioException("Escribe la referencia de Nequi tal como sale en el comprobante (6 a 20 letras o números).");
        }
        if (estado == EstadoPago.VERIFICADO) throw new ReglaNegocioException("Este turno ya está pagado.");
        if (estado == EstadoPago.REPORTADO) throw new ReglaNegocioException("Ya reportaste el pago; el Coordinador lo está verificando.");
        this.turno = t;
        this.valor = valor;
        this.metodo = MetodoPago.NEQUI;
        this.referencia = r;
        this.estado = EstadoPago.REPORTADO;
        this.reportadoEn = ahora;
        this.observacion = null;
        this.verificadoPor = null;
        this.verificadoEn = null;
    }

    /** El Coordinador recibe el efectivo: queda pagado de una vez. */
    public void registrarEfectivo(Turno t, BigDecimal valor, String coordinador, LocalDateTime ahora) {
        if (estado == EstadoPago.VERIFICADO) throw new ReglaNegocioException("Este turno ya está pagado.");
        this.turno = t;
        this.valor = valor;
        this.metodo = MetodoPago.EFECTIVO;
        this.referencia = null;
        this.estado = EstadoPago.VERIFICADO;
        this.reportadoEn = ahora;
        this.verificadoPor = coordinador;
        this.verificadoEn = ahora;
        this.observacion = null;
    }

    /** El Coordinador revisa la referencia de Nequi. Rechazar exige el motivo. */
    public void verificar(boolean aprobado, String coordinador, String motivo, LocalDateTime ahora) {
        if (estado != EstadoPago.REPORTADO) throw new ReglaNegocioException("Este pago no está por verificar.");
        if (!aprobado && (motivo == null || motivo.isBlank())) {
            throw new ReglaNegocioException("Escribe por qué rechazas el pago.");
        }
        this.estado = aprobado ? EstadoPago.VERIFICADO : EstadoPago.RECHAZADO;
        this.verificadoPor = coordinador;
        this.verificadoEn = ahora;
        this.observacion = aprobado ? null : motivo.trim();
    }

    public Long getId() { return id; }
    public Turno getTurno() { return turno; }
    public BigDecimal getValor() { return valor; }
    public MetodoPago getMetodo() { return metodo; }
    public String getReferencia() { return referencia; }
    public EstadoPago getEstado() { return estado; }
    public LocalDateTime getReportadoEn() { return reportadoEn; }
    public String getVerificadoPor() { return verificadoPor; }
    public LocalDateTime getVerificadoEn() { return verificadoEn; }
    public String getObservacion() { return observacion; }
}
