package com.enbuenasmanos.model;

import jakarta.persistence.*;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Sprint 3 · HU-14 y HU-15.
 * RN-05: dosis no registrada 30 minutos después de su hora.
 * RN-07: novedad urgente reportada por el cuidador, con el contacto de emergencia.
 * La ven la familia del adulto mayor y el Coordinador, que la atiende.
 */
@Entity
@Table(name = "alertas")
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "turno_id")
    private Turno turno;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoAlerta tipo;

    /** Para dosis omitidas: el medicamento y la hora en que tocaba. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medicamento_id")
    private Medicamento medicamento;

    @Column(name = "hora_programada")
    private LocalDateTime horaProgramada;

    /** Para novedades urgentes: la entrada de la bitácora que la originó. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entrada_id")
    private EntradaBitacora entrada;

    @Column(nullable = false, length = 500)
    private String mensaje;

    /** Contacto de emergencia del adulto mayor al momento de la alerta (RN-07). */
    @Column(name = "contacto_emergencia", length = 200)
    private String contactoEmergencia;

    @Column(name = "creada_en", nullable = false)
    private LocalDateTime creadaEn;

    @Column(name = "atendida_en")
    private LocalDateTime atendidaEn;

    @Column(name = "atendida_por", length = 120)
    private String atendidaPor;

    @Column(name = "nota_atencion", length = 300)
    private String notaAtencion;

    public boolean isPendiente() { return atendidaEn == null; }

    /** Minutos que tardó la coordinación en atenderla. */
    public long getMinutosAtencion() {
        return atendidaEn == null ? 0 : Duration.between(creadaEn, atendidaEn).toMinutes();
    }

    public static Alerta dosisOmitida(Turno t, Medicamento m, LocalDateTime programada, LocalDateTime ahora) {
        Alerta a = base(t, TipoAlerta.MEDICAMENTO_OMITIDO, ahora);
        a.medicamento = m;
        a.horaProgramada = programada;
        a.mensaje = "No se registró " + m.getNombre() + " (" + m.getDosis() + ") de las "
                + programada.toLocalTime() + " para " + t.getAdultoMayor().getNombre() + ".";
        return a;
    }

    public static Alerta novedadUrgente(Turno t, EntradaBitacora e, LocalDateTime ahora) {
        Alerta a = base(t, TipoAlerta.NOVEDAD_URGENTE, ahora);
        a.entrada = e;
        String m = "Novedad urgente con " + t.getAdultoMayor().getNombre() + ": " + e.getDescripcion();
        a.mensaje = m.length() > 500 ? m.substring(0, 500) : m;
        return a;
    }

    private static Alerta base(Turno t, TipoAlerta tipo, LocalDateTime ahora) {
        Alerta a = new Alerta();
        a.turno = t;
        a.tipo = tipo;
        a.creadaEn = ahora;
        AdultoMayor am = t.getAdultoMayor();
        if (am.getContactoNombre() != null) {
            a.contactoEmergencia = am.getContactoNombre()
                    + (am.getContactoParentesco() == null ? "" : " (" + am.getContactoParentesco() + ")")
                    + (am.getContactoTelefono() == null ? "" : " · " + am.getContactoTelefono());
        }
        return a;
    }

    public void atender(String quien, String nota, LocalDateTime ahora) {
        atendidaEn = ahora;
        atendidaPor = quien;
        notaAtencion = nota == null || nota.isBlank() ? null : nota.trim();
    }

    public Long getId() { return id; }
    public Turno getTurno() { return turno; }
    public TipoAlerta getTipo() { return tipo; }
    public Medicamento getMedicamento() { return medicamento; }
    public LocalDateTime getHoraProgramada() { return horaProgramada; }
    public EntradaBitacora getEntrada() { return entrada; }
    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }
    public String getContactoEmergencia() { return contactoEmergencia; }
    public LocalDateTime getCreadaEn() { return creadaEn; }
    public LocalDateTime getAtendidaEn() { return atendidaEn; }
    public String getAtendidaPor() { return atendidaPor; }
    public String getNotaAtencion() { return notaAtencion; }
}
