package com.enbuenasmanos.model;

import com.enbuenasmanos.excepcion.ReglaNegocioException;
import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Entrada de la bitácora del turno (HU-11).
 * RN-06: es inalterable. @Immutable hace que Hibernate nunca la actualice
 * y en la base un trigger impide modificarla o borrarla.
 */
@Entity
@Immutable
@Table(name = "bitacora_entradas")
public class EntradaBitacora {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "turno_id")
    private Turno turno;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id")
    private Usuario autor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoEntrada tipo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medicamento_id")
    private Medicamento medicamento;

    /** Nombre y dosis del medicamento al momento de registrarlo. */
    @Column(length = 150)
    private String medicamentoTexto;

    @Column(nullable = false, length = 500)
    private String descripcion;

    /** Si es una corrección, la entrada que corrige (RN-06). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "corrige_a_id")
    private EntradaBitacora corrigeA;

    /** Sprint 3 (RN-07): novedad urgente que avisa de inmediato a la familia y al Coordinador. */
    @Column(nullable = false)
    private boolean urgente;

    /** Hora del servidor, no la del celular del cuidador. */
    @Column(nullable = false)
    private LocalDateTime registradaEn;

    protected EntradaBitacora() { }

    public EntradaBitacora(Turno turno, Usuario autor, TipoEntrada tipo, Medicamento medicamento,
                           String descripcion, EntradaBitacora corrigeA, LocalDateTime registradaEn) {
        this.turno = turno;
        this.autor = autor;
        this.tipo = tipo;
        this.medicamento = medicamento;
        this.medicamentoTexto = medicamento == null ? null : medicamento.getNombre() + " · " + medicamento.getDosis();
        this.descripcion = descripcion;
        this.corrigeA = corrigeA;
        this.registradaEn = registradaEn;
    }

    public EntradaBitacora(Turno turno, Usuario autor, TipoEntrada tipo, Medicamento medicamento,
                           String descripcion, EntradaBitacora corrigeA, LocalDateTime registradaEn, boolean urgente) {
        this(turno, autor, tipo, medicamento, descripcion, corrigeA, registradaEn);
        this.urgente = urgente && tipo == TipoEntrada.NOVEDAD;
    }

    /**
     * HU-11: arma una entrada nueva validando las reglas.
     * RN-04 lo revisa el turno; al registrar un medicamento se elige de la lista programada.
     */
    public static EntradaBitacora nueva(Turno turno, Usuario autor, TipoEntrada tipo, Long medicamentoId,
                                        String descripcion, EntradaBitacora corrige, boolean urgente, LocalDateTime ahora) {
        turno.exigirBitacoraAbierta(autor);
        if (tipo == null) throw new ReglaNegocioException("Elige el tipo de entrada.");
        String texto = descripcion == null ? "" : descripcion.trim();
        if (texto.length() > 500) throw new ReglaNegocioException("La descripción tiene máximo 500 caracteres.");
        Medicamento med = null;
        if (tipo == TipoEntrada.MEDICAMENTO) {
            med = turno.getAdultoMayor().getMedicamentos().stream()
                    .filter(m -> m.getId().equals(medicamentoId))
                    .findFirst()
                    .orElseThrow(() -> new ReglaNegocioException("Elige un medicamento de la lista programada."));
            if (texto.isEmpty()) texto = "Administrado: " + med.getNombre() + " (" + med.getDosis() + ")";
        }
        if (texto.isEmpty()) throw new ReglaNegocioException("Escribe qué pasó.");
        if (urgente && tipo != TipoEntrada.NOVEDAD) {
            throw new ReglaNegocioException("Solo una novedad se puede marcar como urgente.");
        }
        return new EntradaBitacora(turno, autor, tipo, med, texto, corrige, ahora, urgente);
    }

    /** Ids de las entradas que ya tienen una corrección (se muestran tachadas, no se borran). */
    public static Set<Long> corregidas(List<EntradaBitacora> lista) {
        return lista.stream()
                .filter(e -> e.getCorrigeA() != null)
                .map(e -> e.getCorrigeA().getId())
                .collect(Collectors.toSet());
    }

    public boolean isUrgente() { return urgente; }

    public Long getId() { return id; }
    public Turno getTurno() { return turno; }
    public Usuario getAutor() { return autor; }
    public TipoEntrada getTipo() { return tipo; }
    public Medicamento getMedicamento() { return medicamento; }
    public String getMedicamentoTexto() { return medicamentoTexto; }
    public String getDescripcion() { return descripcion; }
    public EntradaBitacora getCorrigeA() { return corrigeA; }
    public LocalDateTime getRegistradaEn() { return registradaEn; }
}
