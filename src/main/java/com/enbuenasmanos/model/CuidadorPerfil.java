package com.enbuenasmanos.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Datos profesionales del cuidador y su estado de verificacion (HU-06, HU-07). */
@Entity
@Table(name = "cuidadores")
public class CuidadorPerfil {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "usuario_id", unique = true)
    private Usuario usuario;

    @Pattern(regexp = "^$|\\d{5,12}", message = "Solo números, entre 5 y 12 dígitos")
    @Column(length = 12)
    private String cedula;

    @Size(max = 300, message = "Máximo 300 caracteres")
    @Column(length = 300)
    private String formacion;

    @Min(value = 0, message = "No puede ser negativo")
    @Max(value = 60, message = "Revisa los años de experiencia")
    private int experienciaAnios;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCuidador estado = EstadoCuidador.PENDIENTE;

    @Column(length = 300)
    private String motivoEstado;

    private LocalDateTime fechaRevision;

    @Column(length = 120)
    private String revisadoPor;

    @OneToMany(mappedBy = "cuidador", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("subidoEn DESC")
    private List<Documento> documentos = new ArrayList<>();

    // ---------- Hoja de vida pública ----------
    @Column(length = 600)
    private String perfilProfesional;

    @Column(length = 60)
    private String ciudad;

    /** Separadas por comas: "Primeros auxilios, Movilización de pacientes". */
    @Column(length = 300)
    private String habilidades;

    @Column(length = 120)
    private String idiomas;

    @Column(length = 120)
    private String disponibilidad;

    @OneToMany(mappedBy = "cuidador", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("anioInicio DESC")
    private List<HojaVidaItem> itemsHojaVida = new ArrayList<>();

    public List<String> getListaHabilidades() {
        if (habilidades == null || habilidades.isBlank()) return List.of();
        return Arrays.stream(habilidades.split(",")).map(String::trim).filter(h -> !h.isEmpty()).toList();
    }

    public List<HojaVidaItem> getExperiencias() {
        return itemsHojaVida.stream().filter(i -> i.getTipo() == TipoItemHojaVida.EXPERIENCIA).toList();
    }

    public List<HojaVidaItem> getEstudios() {
        return itemsHojaVida.stream().filter(i -> i.getTipo() == TipoItemHojaVida.ESTUDIO).toList();
    }

    public boolean isIdentidadVerificada() { return contar(TipoDocumento.CEDULA) > 0; }

    public long getNumeroReferencias() { return contar(TipoDocumento.REFERENCIA); }

    /** Certificado de formación vigente más reciente, para mostrar "vigente hasta". */
    public Documento getCertificadoVigente() {
        return documentos.stream()
                .filter(d -> d.getTipo() == TipoDocumento.CERTIFICADO && !d.isVencido())
                .findFirst().orElse(null);
    }

    /** RN-01: cédula, certificado y dos referencias. */
    public static final int REFERENCIAS_MINIMAS = 2;

    /** Lo que le falta al cuidador para poder ser verificado. Lista vacía = puede verificarse. */
    public List<String> faltantes() {
        List<String> f = new ArrayList<>();
        if (cedula == null || cedula.isBlank()) f.add("Número de cédula en el perfil");
        if (formacion == null || formacion.isBlank()) f.add("Formación en el perfil");
        if (contar(TipoDocumento.CEDULA) < 1) f.add("Foto o PDF de la cédula");
        if (contar(TipoDocumento.CERTIFICADO) < 1) f.add("Certificado de formación");
        long refs = contar(TipoDocumento.REFERENCIA);
        if (refs < REFERENCIAS_MINIMAS) f.add("Referencias (" + refs + " de " + REFERENCIAS_MINIMAS + ")");
        documentos.stream().filter(Documento::isVencido)
                .forEach(d -> f.add(d.getTipo().getNombre() + " vencido: " + d.getNombreArchivo()));
        return f;
    }

    /** Cambia el estado de verificación (HU-07). */
    public void cambiarEstado(EstadoCuidador nuevo, String motivo, String actor, LocalDateTime cuando) {
        this.estado = nuevo;
        this.motivoEstado = motivo;
        this.fechaRevision = cuando;
        this.revisadoPor = actor;
    }

    // ---------- HU-06: perfil, hoja de vida y documentos ----------

    public static final java.util.Set<String> TIPOS_PERMITIDOS = java.util.Set.of("application/pdf", "image/jpeg", "image/png");

    private static String limpio(String texto, int maximo, String campo) {
        if (texto == null || texto.isBlank()) return null;
        String t = texto.trim();
        if (t.length() > maximo) throw new IllegalArgumentException(campo + ": máximo " + maximo + " caracteres.");
        return t;
    }

    /** Datos básicos para la verificación. */
    public void actualizarPerfil(String cedula, String formacion, int experiencia) {
        if (cedula == null || !cedula.trim().matches("\\d{5,12}")) {
            throw new IllegalArgumentException("La cédula debe tener solo números, entre 5 y 12 dígitos.");
        }
        if (formacion == null || formacion.isBlank() || formacion.length() > 300) {
            throw new IllegalArgumentException("Escribe tu formación (máximo 300 caracteres).");
        }
        if (experiencia < 0 || experiencia > 60) throw new IllegalArgumentException("Revisa los años de experiencia.");
        this.cedula = cedula.trim();
        this.formacion = formacion.trim();
        this.experienciaAnios = experiencia;
    }

    public void actualizarHojaDeVida(String perfilProfesional, String ciudad, String habilidades,
                                     String idiomas, String disponibilidad) {
        this.perfilProfesional = limpio(perfilProfesional, 600, "Perfil profesional");
        this.ciudad = limpio(ciudad, 60, "Ciudad");
        this.habilidades = limpio(habilidades, 300, "Habilidades");
        this.idiomas = limpio(idiomas, 120, "Idiomas");
        this.disponibilidad = limpio(disponibilidad, 120, "Disponibilidad");
    }

    public HojaVidaItem agregarItem(TipoItemHojaVida tipo, String titulo, String lugar, Integer anioInicio,
                                    Integer anioFin, String descripcion, int anioActual) {
        if (tipo == null) throw new IllegalArgumentException("Elige si es experiencia o estudio.");
        String t = limpio(titulo, 120, "Cargo o título");
        if (t == null) throw new IllegalArgumentException("Escribe el cargo o el título.");
        if (anioInicio == null || anioInicio < 1950 || anioInicio > anioActual) {
            throw new IllegalArgumentException("Revisa el año de inicio.");
        }
        if (anioFin != null && (anioFin < anioInicio || anioFin > anioActual)) {
            throw new IllegalArgumentException("El año de fin no puede ser antes del inicio ni en el futuro.");
        }
        HojaVidaItem item = new HojaVidaItem();
        item.setCuidador(this);
        item.setTipo(tipo);
        item.setTitulo(t);
        item.setLugar(limpio(lugar, 120, "Lugar"));
        item.setAnioInicio(anioInicio);
        item.setAnioFin(anioFin);
        item.setDescripcion(limpio(descripcion, 400, "Descripción"));
        itemsHojaVida.add(item);
        return item;
    }

    public void quitarItem(Long itemId) {
        if (!itemsHojaVida.removeIf(i -> i.getId().equals(itemId))) {
            throw new IllegalArgumentException("Ese dato no es de tu hoja de vida.");
        }
    }

    /** Agrega un documento; si estaba RECHAZADO vuelve a PENDIENTE para una nueva revisión. */
    public Documento agregarDocumento(TipoDocumento tipo, String nombreArchivo, String contentType, long tamano,
                                      byte[] datos, java.time.LocalDate vence, java.time.LocalDate hoy) {
        if (datos == null || datos.length == 0) throw new IllegalArgumentException("Elige un archivo");
        if (!TIPOS_PERMITIDOS.contains(contentType)) throw new IllegalArgumentException("Solo se aceptan archivos PDF, JPG o PNG");
        if (vence != null && vence.isBefore(hoy)) throw new IllegalArgumentException("Ese documento ya está vencido");
        Documento d = new Documento();
        d.setCuidador(this);
        d.setTipo(tipo);
        String nombre = nombreArchivo == null ? "documento" : nombreArchivo;
        d.setNombreArchivo(nombre.length() > 150 ? nombre.substring(0, 150) : nombre);
        d.setContentType(contentType);
        d.setTamano(tamano);
        d.setDatos(datos);
        d.setFechaVencimiento(vence);
        documentos.add(d);
        if (estado == EstadoCuidador.RECHAZADO) {
            estado = EstadoCuidador.PENDIENTE;
            motivoEstado = null;
        }
        return d;
    }

    public void quitarDocumento(Long documentoId) {
        if (estado == EstadoCuidador.VERIFICADO) {
            throw new IllegalStateException("Ya estás verificado; pide al Coordinador cualquier cambio de documentos");
        }
        if (!documentos.removeIf(d -> d.getId().equals(documentoId))) {
            throw new IllegalArgumentException("Ese documento no es tuyo");
        }
    }

    // ---------- Sprint 3 · RN-08: calificaciones ----------
    @Column(name = "requiere_revision", nullable = false)
    private boolean requiereRevision;

    @Column(name = "calificacion_promedio", precision = 3, scale = 2)
    private java.math.BigDecimal calificacionPromedio;

    @Column(name = "total_calificaciones", nullable = false)
    private int totalCalificaciones;

    public boolean isRequiereRevision() { return requiereRevision; }
    public void setRequiereRevision(boolean requiereRevision) { this.requiereRevision = requiereRevision; }
    public java.math.BigDecimal getCalificacionPromedio() { return calificacionPromedio; }
    public void setCalificacionPromedio(java.math.BigDecimal calificacionPromedio) { this.calificacionPromedio = calificacionPromedio; }
    public int getTotalCalificaciones() { return totalCalificaciones; }
    public void setTotalCalificaciones(int totalCalificaciones) { this.totalCalificaciones = totalCalificaciones; }

    public long contar(TipoDocumento tipo) {
        return documentos.stream().filter(d -> d.getTipo() == tipo).count();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getCedula() { return cedula; }
    public void setCedula(String cedula) { this.cedula = cedula; }
    public String getFormacion() { return formacion; }
    public void setFormacion(String formacion) { this.formacion = formacion; }
    public int getExperienciaAnios() { return experienciaAnios; }
    public void setExperienciaAnios(int experienciaAnios) { this.experienciaAnios = experienciaAnios; }
    public EstadoCuidador getEstado() { return estado; }
    public void setEstado(EstadoCuidador estado) { this.estado = estado; }
    public String getMotivoEstado() { return motivoEstado; }
    public void setMotivoEstado(String motivoEstado) { this.motivoEstado = motivoEstado; }
    public LocalDateTime getFechaRevision() { return fechaRevision; }
    public void setFechaRevision(LocalDateTime fechaRevision) { this.fechaRevision = fechaRevision; }
    public String getRevisadoPor() { return revisadoPor; }
    public void setRevisadoPor(String revisadoPor) { this.revisadoPor = revisadoPor; }
    public String getPerfilProfesional() { return perfilProfesional; }
    public void setPerfilProfesional(String perfilProfesional) { this.perfilProfesional = perfilProfesional; }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
    public String getHabilidades() { return habilidades; }
    public void setHabilidades(String habilidades) { this.habilidades = habilidades; }
    public String getIdiomas() { return idiomas; }
    public void setIdiomas(String idiomas) { this.idiomas = idiomas; }
    public String getDisponibilidad() { return disponibilidad; }
    public void setDisponibilidad(String disponibilidad) { this.disponibilidad = disponibilidad; }
    public List<HojaVidaItem> getItemsHojaVida() { return itemsHojaVida; }
    public void setItemsHojaVida(List<HojaVidaItem> itemsHojaVida) { this.itemsHojaVida = itemsHojaVida; }
    public List<Documento> getDocumentos() { return documentos; }
    public void setDocumentos(List<Documento> documentos) { this.documentos = documentos; }
}
