package com.enbuenasmanos.config;

import com.enbuenasmanos.model.*;
import com.enbuenasmanos.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Datos ficticios para probar (solo se crean si la base esta vacia).
 * Contrasena de todos los usuarios de prueba: Prueba2026*
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final String CLAVE = "Prueba2026*";
    /** PIN de la ficha de prueba de Rosa. */
    private static final String PIN_FICHA = "1234";

    private final UsuarioRepository usuarios;
    private final AdultoMayorRepository adultos;
    private final CuidadorPerfilRepository perfiles;
    private final TurnoRepository turnos;
    private final EntradaBitacoraRepository bitacora;
    private final AlertaRepository alertas;
    private final CalificacionRepository calificaciones;
    private final PagoRepository pagos;
    private final TarifaRepository tarifas;
    private final PasswordEncoder encoder;

    public DataSeeder(UsuarioRepository usuarios, AdultoMayorRepository adultos, CuidadorPerfilRepository perfiles,
                      TurnoRepository turnos, EntradaBitacoraRepository bitacora, AlertaRepository alertas,
                      CalificacionRepository calificaciones, PagoRepository pagos, TarifaRepository tarifas,
                      PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.adultos = adultos;
        this.perfiles = perfiles;
        this.turnos = turnos;
        this.bitacora = bitacora;
        this.alertas = alertas;
        this.calificaciones = calificaciones;
        this.pagos = pagos;
        this.tarifas = tarifas;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarios.count() == 0) sembrar();
        completarHojasDeVida();
        if (calificaciones.count() == 0 && pagos.count() == 0) sembrarSprint3();
    }

    /** Crea un usuario de prueba (y su perfil si es cuidador). */
    private Usuario crear(String nombre, String correo, String celular, Rol rol) {
        Usuario u = usuarios.save(Usuario.nuevo(nombre, correo, celular, encoder.encode(CLAVE), rol, LocalDateTime.now()));
        if (rol == Rol.CUIDADOR) {
            CuidadorPerfil perfil = new CuidadorPerfil();
            perfil.setUsuario(u);
            perfiles.save(perfil);
        }
        return u;
    }

    private void sembrar() {

        crear("Laura Administradora", "admin@enbuenasmanos.co", "3001112233", Rol.ADMIN);
        crear("Carlos Coordinador", "coordinador@enbuenasmanos.co", "3002223344", Rol.COORDINADOR);

        // Familiar con una ficha y dos medicamentos
        Usuario familiar = crear("Marta Gómez", "familiar@enbuenasmanos.co", "3003334455", Rol.FAMILIAR);
        AdultoMayor a = new AdultoMayor();
        a.setNombre("Rosa Elena Gómez");
        a.setDocumento("28123456");
        a.setFechaNacimiento(LocalDate.of(1944, 3, 12));
        a.setDireccion("Calle 45 # 27-18, Bucaramanga");
        a.setCondiciones("Hipertensión controlada. Camina con caminador.");
        a.setAlergias("Penicilina");
        a.setContactoNombre("Marta Gómez");
        a.setContactoParentesco("Hija");
        a.setContactoTelefono("3003334455");
        a.setFamiliar(familiar);
        a.getMedicamentos().add(med(a, "Losartán", "1 tableta de 50 mg", "08:00, 20:00", "Con agua, después del desayuno y la comida"));
        a.getMedicamentos().add(med(a, "Calcio + vitamina D", "1 tableta", "13:00", "Con el almuerzo"));
        a.setPinHash(encoder.encode(PIN_FICHA));
        adultos.save(a);

        // Cuidador pendiente: tiene perfil pero aun no sube documentos
        crear("Andrés Pérez", "cuidador@enbuenasmanos.co", "3004445566", Rol.CUIDADOR);

        // Cuidadores ya verificados, para la vista publica y para asignar turnos
        CuidadorPerfil sandra = verificado("Sandra Rojas", "sandra@enbuenasmanos.co", "3005556677", "1098765432",
                "Auxiliar de enfermería (SENA). Curso de primeros auxilios.", 6);
        CuidadorPerfil jorge = verificado("Jorge Medina", "jorge@enbuenasmanos.co", "3006667788", "1095123987",
                "Técnico en atención a la primera infancia y al adulto mayor.", 4);

        // ---------- Sprint 2: turnos de ejemplo ----------
        Usuario sandraU = sandra.getUsuario();
        LocalDateTime ahora = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);

        // 1. Turno en curso con Sandra (la familia ve la bitacora en tiempo real)
        Turno enCurso = turno(a, familiar, ahora.minusHours(2), 8, EstadoTurno.EN_CURSO, sandra,
                "Le gusta caminar un rato después del almuerzo.");
        enCurso.setLlegadaEn(enCurso.getInicio().plusMinutes(5));
        turnos.save(enCurso);
        Medicamento losartan = a.getMedicamentos().stream().filter(m -> m.getNombre().equals("Losartán")).findFirst().orElseThrow();
        bitacora.save(new EntradaBitacora(enCurso, sandraU, TipoEntrada.ANIMO, null,
                "Llegué y la encontré tranquila, viendo televisión.", null, enCurso.getInicio().plusMinutes(10)));
        bitacora.save(new EntradaBitacora(enCurso, sandraU, TipoEntrada.MEDICAMENTO, losartan,
                "Administrado: Losartán (1 tableta de 50 mg) con agua.", null, enCurso.getInicio().plusMinutes(40)));
        bitacora.save(new EntradaBitacora(enCurso, sandraU, TipoEntrada.COMIDA, null,
                "Comió media porción de sopa y un jugo de guayaba.", null, enCurso.getInicio().plusMinutes(95)));

        // 2. Turno de mañana sin cuidador: el coordinador lo asigna
        turno(a, familiar, ahora.toLocalDate().plusDays(1).atTime(8, 0), 8, EstadoTurno.SOLICITADO, null,
                "Acompañarla a la cita de control a las 10:00.");

        // 3. Turno asignado a Jorge que él todavia no confirma
        turno(a, familiar, ahora.toLocalDate().plusDays(2).atTime(14, 0), 4, EstadoTurno.ASIGNADO, jorge, null);

        // 4. Turno de hace tres dias ya finalizado
        Turno pasado = turno(a, familiar, ahora.toLocalDate().minusDays(3).atTime(8, 0), 4, EstadoTurno.FINALIZADO, jorge, null);
        pasado.setLlegadaEn(pasado.getInicio().minusMinutes(3));
        pasado.setSalidaEn(pasado.getFin().plusMinutes(2));
        turnos.save(pasado);
        bitacora.save(new EntradaBitacora(pasado, jorge.getUsuario(), TipoEntrada.MEDICAMENTO, losartan,
                "Administrado: Losartán (1 tableta de 50 mg).", null, pasado.getInicio().plusMinutes(5)));
        bitacora.save(new EntradaBitacora(pasado, jorge.getUsuario(), TipoEntrada.NOVEDAD, null,
                "Se quejó de dolor en la rodilla izquierda; le apliqué compresa tibia.", null, pasado.getInicio().plusHours(2)));
    }

    // =====================================================================
    //  Sprint 3: tarifas en los turnos, calificaciones, pagos y alertas de ejemplo
    // =====================================================================
    private void sembrarSprint3() {
        Usuario familiar = usuarios.findByCorreoIgnoreCase("familiar@enbuenasmanos.co").orElse(null);
        CuidadorPerfil sandra = usuarios.findByCorreoIgnoreCase("sandra@enbuenasmanos.co").flatMap(perfiles::findByUsuario).orElse(null);
        CuidadorPerfil jorge = usuarios.findByCorreoIgnoreCase("jorge@enbuenasmanos.co").flatMap(perfiles::findByUsuario).orElse(null);
        if (familiar == null || sandra == null || jorge == null) return;
        AdultoMayor rosa = adultos.findByFamiliarOrderByNombreAsc(familiar).stream().findFirst().orElse(null);
        if (rosa == null) return;

        // Valor de cada turno según la tarifa vigente
        for (Turno t : turnos.findAll()) {
            if (t.getValor() == null) {
                t.setValor(tarifas.valorPara(t.getDuracionHoras()));
                turnos.save(t);
            }
        }
        LocalDateTime ahora = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);
        Medicamento calcio = rosa.getMedicamentos().stream().filter(m -> m.getNombre().startsWith("Calcio")).findFirst().orElse(null);
        Medicamento losartan = rosa.getMedicamentos().stream().filter(m -> m.getNombre().equals("Losartán")).findFirst().orElse(null);

        // 1. Turno de Sandra de hace 6 días: calificado con 5 y pagado por Nequi
        Turno conSandra = turno(rosa, familiar, ahora.toLocalDate().minusDays(6).atTime(8, 0), 8, EstadoTurno.FINALIZADO, sandra,
                "Ayudarle con el baño en la mañana.");
        conSandra.setLlegadaEn(conSandra.getInicio().minusMinutes(5));
        conSandra.setSalidaEn(conSandra.getFin());
        conSandra.setValor(tarifas.valorPara(8));
        turnos.save(conSandra);
        if (losartan != null) {
            bitacora.save(new EntradaBitacora(conSandra, sandra.getUsuario(), TipoEntrada.MEDICAMENTO, losartan,
                    "Administrado: Losartán (1 tableta de 50 mg).", null, conSandra.getInicio().plusMinutes(10)));
        }
        calificaciones.save(Calificacion.de(conSandra, familiar, 5,
                "Muy puntual y cariñosa con mi mamá. La bitácora estuvo al día.", conSandra.getFin().plusHours(2)));
        Pago pagoSandra = new Pago();
        pagoSandra.reportarNequi(conSandra, "M7K2P9Q4", conSandra.getValor(), conSandra.getFin().plusHours(3));
        pagoSandra.verificar(true, "coordinador@enbuenasmanos.co", null, conSandra.getFin().plusHours(5));
        pagos.save(pagoSandra);
        // La dosis de calcio de la 1:00 p. m. no se registró: alerta ya atendida por la coordinación
        if (calcio != null) {
            Alerta omitida = Alerta.dosisOmitida(conSandra, calcio, conSandra.getInicio().toLocalDate().atTime(13, 0),
                    conSandra.getInicio().toLocalDate().atTime(13, 31));
            omitida.atender("coordinador@enbuenasmanos.co",
                    "Llamé a Sandra: sí se lo dio pero olvidó registrarlo. Se le recordó el procedimiento.",
                    conSandra.getInicio().toLocalDate().atTime(13, 40));
            alertas.save(omitida);
        }

        // 2. El turno finalizado de Jorge (Sprint 2) se califica con 2 → pasa a revisión (RN-08)
        turnos.findByEstado(EstadoTurno.FINALIZADO).stream()
                .filter(t -> t.getCuidador() != null && t.getCuidador().getId().equals(jorge.getId()))
                .findFirst().ifPresent(t -> {
                    calificaciones.save(Calificacion.de(t, familiar, 2,
                            "Llegó a tiempo, pero no registró el almuerzo y se fue sin avisar.", t.getFin().plusHours(1)));
                    // La familia reportó el pago por Nequi y el coordinador aún no lo verifica
                    Pago reportado = new Pago();
                    reportado.reportarNequi(t, "NQ48H2KL7", Pago.valorACobrar(t, 50), t.getFin().plusHours(4));
                    pagos.save(reportado);
                });

        // 3. Turno cancelado ayer con menos de 24 h: se cobra el 50 % (pendiente de cobro en efectivo)
        Turno cancelado = turno(rosa, familiar, ahora.toLocalDate().minusDays(1).atTime(14, 0), 4, EstadoTurno.CANCELADO, null, null);
        cancelado.setCanceladoEn(cancelado.getInicio().minusHours(5));
        cancelado.setCancelacionConCosto(true);
        cancelado.setMotivoCancelacion("Nos salió una cita médica a la misma hora.");
        cancelado.setValor(tarifas.valorPara(4));
        turnos.save(cancelado);

        // 4. Novedad urgente en el turno en curso: alerta pendiente para familia y coordinación (RN-07)
        turnos.findByEstado(EstadoTurno.EN_CURSO).stream().findFirst().ifPresent(t -> {
            EntradaBitacora urgente = bitacora.save(new EntradaBitacora(t, t.getCuidador().getUsuario(), TipoEntrada.NOVEDAD, null,
                    "Se mareó al levantarse de la silla. La senté y le tomé la tensión: 150/95. Sigue consciente y hablando.",
                    null, t.getInicio().plusMinutes(110), true));
            alertas.save(Alerta.novedadUrgente(t, urgente, urgente.getRegistradaEn()));
        });

        actualizarPromedio(sandra);
        actualizarPromedio(jorge);
    }

    private void actualizarPromedio(CuidadorPerfil c) {
        List<Calificacion> todas = calificaciones.findByCuidador(c);
        c.setTotalCalificaciones(todas.size());
        if (!todas.isEmpty()) {
            double prom = todas.stream().mapToInt(Calificacion::getPuntaje).average().orElse(0);
            c.setCalificacionPromedio(BigDecimal.valueOf(prom).setScale(2, RoundingMode.HALF_UP));
            c.setRequiereRevision(prom < 3);
        }
        perfiles.save(c);
    }

    /**
     * Hojas de vida de ejemplo. Se llenan también en bases que ya tenían los datos
     * del Sprint 2 (solo si el cuidador todavía no escribió su perfil).
     */
    private void completarHojasDeVida() {
        usuarios.findByCorreoIgnoreCase("sandra@enbuenasmanos.co").flatMap(perfiles::findByUsuario)
                .filter(p -> p.getPerfilProfesional() == null)
                .ifPresent(p -> {
                    p.setPerfilProfesional("Auxiliar de enfermería con seis años acompañando a adultos mayores en casa. "
                            + "Me especializo en pacientes con hipertensión, diabetes y movilidad reducida. "
                            + "Soy puntual, paciente y llevo un registro claro de cada medicamento para que la familia esté tranquila.");
                    p.setCiudad("Bucaramanga");
                    p.setHabilidades("Administración de medicamentos, Toma de signos vitales, Movilización y traslados, Primeros auxilios, Acompañamiento a citas médicas");
                    p.setIdiomas("Español");
                    p.setDisponibilidad("Lunes a sábado · turnos de día y de noche");
                    p.getItemsHojaVida().add(item(p, TipoItemHojaVida.EXPERIENCIA, "Cuidadora domiciliaria", "Atención particular a familias de Cabecera",
                            2022, null, "Cuidado diario de dos adultos mayores con hipertensión: medicamentos, alimentación y acompañamiento a controles."));
                    p.getItemsHojaVida().add(item(p, TipoItemHojaVida.EXPERIENCIA, "Auxiliar de enfermería", "Hogar geriátrico Los Pinos, Floridablanca",
                            2019, 2022, "Atención de 12 residentes por turno, curaciones básicas y registro de signos vitales."));
                    p.getItemsHojaVida().add(item(p, TipoItemHojaVida.ESTUDIO, "Técnico laboral en Auxiliar de Enfermería", "SENA, regional Santander",
                            2017, 2018, null));
                    p.getItemsHojaVida().add(item(p, TipoItemHojaVida.ESTUDIO, "Curso de primeros auxilios", "Cruz Roja Colombiana",
                            2023, 2023, null));
                    perfiles.save(p);
                });
        usuarios.findByCorreoIgnoreCase("jorge@enbuenasmanos.co").flatMap(perfiles::findByUsuario)
                .filter(p -> p.getPerfilProfesional() == null)
                .ifPresent(p -> {
                    p.setPerfilProfesional("Técnico en atención al adulto mayor. Me gusta mantener a los pacientes activos con caminatas "
                            + "y ejercicios suaves, y acompañarlos con buena conversación. Tengo experiencia con pacientes con Alzheimer leve.");
                    p.setCiudad("Floridablanca");
                    p.setHabilidades("Estimulación cognitiva, Ejercicios de movilidad, Acompañamiento nocturno, Preparación de comidas");
                    p.setIdiomas("Español, inglés básico");
                    p.setDisponibilidad("Tardes y noches, fines de semana");
                    p.getItemsHojaVida().add(item(p, TipoItemHojaVida.EXPERIENCIA, "Cuidador de adulto mayor", "Fundación Años Dorados",
                            2021, null, "Acompañamiento a adultos mayores con Alzheimer leve y actividades de estimulación."));
                    p.getItemsHojaVida().add(item(p, TipoItemHojaVida.ESTUDIO, "Técnico en atención integral al adulto mayor", "Instituto Técnico de Santander",
                            2019, 2020, null));
                    perfiles.save(p);
                });
    }

    private static HojaVidaItem item(CuidadorPerfil p, TipoItemHojaVida tipo, String titulo, String lugar,
                                     Integer desde, Integer hasta, String descripcion) {
        HojaVidaItem i = new HojaVidaItem();
        i.setCuidador(p);
        i.setTipo(tipo);
        i.setTitulo(titulo);
        i.setLugar(lugar);
        i.setAnioInicio(desde);
        i.setAnioFin(hasta);
        i.setDescripcion(descripcion);
        return i;
    }

    private CuidadorPerfil verificado(String nombre, String correo, String celular, String cedula, String formacion, int anios) {
        Usuario u = crear(nombre, correo, celular, Rol.CUIDADOR);
        CuidadorPerfil p = perfiles.findByUsuario(u).orElseThrow();
        p.setCedula(cedula);
        p.setFormacion(formacion);
        p.setExperienciaAnios(anios);
        p.getDocumentos().add(doc(p, TipoDocumento.CEDULA, "cedula.pdf", null));
        p.getDocumentos().add(doc(p, TipoDocumento.CERTIFICADO, "certificado.pdf", LocalDate.now().plusYears(2)));
        p.getDocumentos().add(doc(p, TipoDocumento.REFERENCIA, "referencia-1.pdf", null));
        p.getDocumentos().add(doc(p, TipoDocumento.REFERENCIA, "referencia-2.pdf", null));
        p.setEstado(EstadoCuidador.VERIFICADO);
        p.setFechaRevision(LocalDateTime.now());
        p.setRevisadoPor("coordinador@enbuenasmanos.co");
        return perfiles.save(p);
    }

    private Turno turno(AdultoMayor a, Usuario familiar, LocalDateTime inicio, int horas, EstadoTurno estado,
                        CuidadorPerfil cuidador, String indicaciones) {
        Turno t = new Turno();
        t.setAdultoMayor(a);
        t.setSolicitadoPor(familiar);
        t.setInicio(inicio);
        t.setFin(inicio.plusHours(horas));
        t.setDuracionHoras(horas);
        t.setEstado(estado);
        t.setIndicaciones(indicaciones);
        t.setCreadoEn(inicio.minusDays(2));
        if (cuidador != null) {
            t.setCuidador(cuidador);
            t.setAsignadoEn(inicio.minusDays(1));
            t.setAsignadoPor("coordinador@enbuenasmanos.co");
            if (estado != EstadoTurno.ASIGNADO) t.setConfirmadoEn(inicio.minusHours(20));
        }
        return turnos.save(t);
    }

    private Medicamento med(AdultoMayor a, String nombre, String dosis, String horas, String indicaciones) {
        Medicamento m = new Medicamento();
        m.setNombre(nombre);
        m.setDosis(dosis);
        m.setHoras(horas);
        m.setIndicaciones(indicaciones);
        m.setAdultoMayor(a);
        return m;
    }

    private Documento doc(CuidadorPerfil p, TipoDocumento tipo, String nombre, LocalDate vence) {
        Documento d = new Documento();
        d.setCuidador(p);
        d.setTipo(tipo);
        d.setNombreArchivo(nombre);
        d.setContentType("application/pdf");
        byte[] pdf = pdfDeEjemplo(tipo.getNombre() + " - documento de ejemplo");
        d.setDatos(pdf);
        d.setTamano(pdf.length);
        d.setFechaVencimiento(vence);
        return d;
    }

    /** PDF minimo de una pagina con un texto, solo para los datos de prueba. */
    private byte[] pdfDeEjemplo(String texto) {
        String t = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("[^A-Za-z0-9 .-]", "");
        String contenido = "BT /F1 18 Tf 72 720 Td (" + t + ") Tj ET";
        String pdf = "%PDF-1.4\n"
                + "1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n"
                + "2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj\n"
                + "3 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 612 792]/Contents 4 0 R/Resources<</Font<</F1 5 0 R>>>>>>endobj\n"
                + "4 0 obj<</Length " + contenido.length() + ">>stream\n" + contenido + "\nendstream endobj\n"
                + "5 0 obj<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>endobj\n"
                + "trailer<</Root 1 0 R>>\n%%EOF";
        return pdf.getBytes(StandardCharsets.ISO_8859_1);
    }
}
