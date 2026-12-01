package com.enbuenasmanos.controller;

import com.enbuenasmanos.config.ReglasNegocio;
import com.enbuenasmanos.model.*;
import com.enbuenasmanos.repository.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Sección del Administrador: usuarios, auditoría, tarifas y reportes (HU-18).
 * Sin capa service: las consultas son de los repositorios y los cálculos se hacen aquí.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    /** Fila del reporte de calificaciones por cuidador. */
    public record FilaCalificacion(String cuidador, long total, double promedio, boolean enRevision) {
        public String getCuidador() { return cuidador; }
        public long getTotal() { return total; }
        public double getPromedio() { return promedio; }
        public boolean isEnRevision() { return enRevision; }
    }

    private final UsuarioRepository usuarios;
    private final CuidadorPerfilRepository cuidadores;
    private final MovimientoRepository movimientos;
    private final TurnoRepository turnos;
    private final AlertaRepository alertas;
    private final CalificacionRepository calificaciones;
    private final PagoRepository pagos;
    private final TarifaRepository tarifas;
    private final PasswordEncoder encoder;
    private final ReglasNegocio reglas;
    private final Clock reloj;

    public AdminController(UsuarioRepository usuarios, CuidadorPerfilRepository cuidadores,
                           MovimientoRepository movimientos, TurnoRepository turnos, AlertaRepository alertas,
                           CalificacionRepository calificaciones, PagoRepository pagos, TarifaRepository tarifas,
                           PasswordEncoder encoder, ReglasNegocio reglas, Clock reloj) {
        this.usuarios = usuarios;
        this.cuidadores = cuidadores;
        this.movimientos = movimientos;
        this.turnos = turnos;
        this.alertas = alertas;
        this.calificaciones = calificaciones;
        this.pagos = pagos;
        this.tarifas = tarifas;
        this.encoder = encoder;
        this.reglas = reglas;
        this.reloj = reloj;
    }

    // ------------------------------------------------------------------ usuarios

    @GetMapping("/usuarios")
    public String usuarios(Model model) {
        model.addAttribute("usuarios", usuarios.findAllByOrderByRolAscNombreAsc());
        model.addAttribute("movimientos", movimientos.findTop50ByOrderByFechaDesc());
        model.addAttribute("rolesInternos", List.of(Rol.COORDINADOR, Rol.ADMIN));
        return "admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/activo")
    @Transactional
    public String cambiarActivo(@PathVariable Long id, Principal p, RedirectAttributes ra) {
        Usuario u = usuarios.findById(id).orElseThrow();
        if (u.getCorreo().equalsIgnoreCase(p.getName())) {
            ra.addFlashAttribute("error", "No puedes desactivar tu propia cuenta");
        } else {
            u.setActivo(!u.isActivo());
            usuarios.save(u);
            movimientos.registrar(p.getName(), u.isActivo() ? "ACTIVAR_USUARIO" : "DESACTIVAR_USUARIO", u.getCorreo());
            ra.addFlashAttribute("ok", "Estado del usuario actualizado.");
        }
        return "redirect:/admin/usuarios";
    }

    /** El Administrador crea las cuentas internas (Coordinador o Administrador). */
    @PostMapping("/usuarios")
    @Transactional
    public String crearInterno(@RequestParam String nombre, @RequestParam String correo,
                               @RequestParam(required = false) String celular, @RequestParam String password,
                               @RequestParam Rol rol, Principal p, RedirectAttributes ra) {
        String error = null;
        if (rol != Rol.COORDINADOR && rol != Rol.ADMIN) error = "Desde aquí solo se crean coordinadores y administradores.";
        else if (nombre == null || nombre.isBlank()) error = "Escribe el nombre.";
        else if (correo == null || !correo.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) error = "Escribe un correo válido.";
        else if (usuarios.existsByCorreoIgnoreCase(correo.trim())) error = "Ya hay una cuenta con ese correo.";
        else if (password == null || !password.matches("^(?=.*[A-Za-z])(?=.*\\d).{8,}$"))
            error = "La contraseña debe tener mínimo 8 caracteres, con letras y números.";
        if (error != null) {
            ra.addFlashAttribute("error", error);
        } else {
            Usuario u = usuarios.save(Usuario.nuevo(nombre, correo, celular, encoder.encode(password), rol,
                    LocalDateTime.now(reloj)));
            movimientos.registrar(p.getName(), "CREAR_USUARIO", u.getCorreo() + " como " + rol.getNombre());
            ra.addFlashAttribute("ok", rol.getNombre() + " creado: " + u.getCorreo());
        }
        return "redirect:/admin/usuarios";
    }

    // ------------------------------------------------------------------ tarifas

    @GetMapping("/tarifas")
    public String tarifas(Model model) {
        model.addAttribute("tarifas", tarifas.findAllByOrderByDuracionHorasAsc());
        model.addAttribute("porcentajeCancelacion", reglas.porcentajeCancelacion());
        return "admin/tarifas";
    }

    /** Cambiar una tarifa no toca los turnos ya solicitados: guardan el valor del día en que se pidieron. */
    @PostMapping("/tarifas/{horas}")
    @Transactional
    public String guardarTarifa(@PathVariable Integer horas, @RequestParam(required = false) BigDecimal valor,
                                Principal p, RedirectAttributes ra) {
        if (!Turno.DURACIONES.contains(horas)) {
            ra.addFlashAttribute("error", "Solo hay turnos de 4, 8 y 12 horas.");
        } else if (valor == null || valor.compareTo(new BigDecimal("10000")) < 0 || valor.compareTo(new BigDecimal("2000000")) > 0) {
            ra.addFlashAttribute("error", "Escribe un valor entre $10.000 y $2.000.000.");
        } else {
            Tarifa t = tarifas.findById(horas).orElseGet(Tarifa::new);
            t.setDuracionHoras(horas);
            t.setValor(valor.setScale(0, RoundingMode.HALF_UP));
            t.setActualizadaEn(LocalDateTime.now(reloj));
            t.setActualizadaPor(p.getName());
            tarifas.save(t);
            movimientos.registrar(p.getName(), "CAMBIAR_TARIFA", horas + " h = $" + t.getValor());
            ra.addFlashAttribute("ok", "Tarifa de " + horas + " horas actualizada.");
        }
        return "redirect:/admin/tarifas";
    }

    // ------------------------------------------------------------------ HU-18 reportes

    @GetMapping("/reportes")
    @Transactional(readOnly = true)
    public String reportes(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                           Model model) {
        LocalDate hoy = LocalDate.now(reloj);
        if (desde == null) desde = hoy.withDayOfMonth(1);
        if (hasta == null) hasta = hoy;
        if (hasta.isBefore(desde)) { LocalDate x = desde; desde = hasta; hasta = x; }
        LocalDateTime ini = desde.atStartOfDay();
        LocalDateTime fin = hasta.plusDays(1).atStartOfDay();

        // 1. Turnos cubiertos
        List<Turno> delPeriodo = turnos.findByInicioBetweenOrderByInicioAsc(ini, fin);
        Map<EstadoTurno, Long> porEstado = new EnumMap<>(EstadoTurno.class);
        for (EstadoTurno e : EstadoTurno.values()) porEstado.put(e, 0L);
        delPeriodo.forEach(t -> porEstado.merge(t.getEstado(), 1L, Long::sum));
        long cancelados = porEstado.get(EstadoTurno.CANCELADO);
        long validos = delPeriodo.size() - cancelados;
        long cubiertos = delPeriodo.stream().filter(t -> t.getCuidador() != null && t.getEstado() != EstadoTurno.CANCELADO).count();
        model.addAttribute("totalTurnos", delPeriodo.size());
        model.addAttribute("porEstado", porEstado);
        model.addAttribute("cubiertos", cubiertos);
        model.addAttribute("turnosValidos", validos);
        Map<EstadoTurno, Long> anchoBarra = new EnumMap<>(EstadoTurno.class);
        porEstado.forEach((e, n) -> anchoBarra.put(e, delPeriodo.isEmpty() ? 0 : Math.round(n * 100.0 / delPeriodo.size())));
        model.addAttribute("anchoBarra", anchoBarra);
        model.addAttribute("porcentajeCubiertos", validos == 0 ? 0 : Math.round(cubiertos * 100.0 / validos));
        model.addAttribute("sinCubrir", delPeriodo.stream()
                .filter(t -> t.getEstado() == EstadoTurno.SOLICITADO).toList());

        // 2. Cumplimiento de medicamentos: dosis que ya debían darse en los turnos atendidos del periodo
        //    (finalizados y en curso) frente a las alertas de dosis sin registrar de esos mismos turnos
        LocalDateTime ahora = LocalDateTime.now(reloj);
        long programadas = 0;
        Set<Long> atendidos = new HashSet<>();
        for (Turno t : delPeriodo) {
            if (t.getEstado() != EstadoTurno.FINALIZADO && t.getEstado() != EstadoTurno.EN_CURSO) continue;
            atendidos.add(t.getId());
            LocalDateTime hastaTurno = t.getSalidaEn() != null ? t.getSalidaEn() : t.getFin();
            if (hastaTurno.isAfter(ahora)) hastaTurno = ahora;
            for (Medicamento m : t.getAdultoMayor().getMedicamentos()) {
                programadas += m.tomasEntre(t.getInicio(), hastaTurno).size();
            }
        }
        List<Alerta> alertasPeriodo = alertas.findByCreadaEnBetween(ini, fin);
        long omitidas = alertasPeriodo.stream().filter(a -> a.getTipo() == TipoAlerta.MEDICAMENTO_OMITIDO)
                .filter(a -> atendidos.contains(a.getTurno().getId())).count();
        long urgentes = alertasPeriodo.stream().filter(a -> a.getTipo() == TipoAlerta.NOVEDAD_URGENTE).count();
        model.addAttribute("dosisProgramadas", programadas);
        model.addAttribute("dosisOmitidas", omitidas);
        model.addAttribute("cumplimiento", programadas == 0 ? 100 : Math.max(0, Math.round((programadas - omitidas) * 100.0 / programadas)));
        model.addAttribute("urgentes", urgentes);
        model.addAttribute("minutosAtencion", alertasPeriodo.stream().filter(a -> !a.isPendiente())
                .mapToLong(Alerta::getMinutosAtencion).average().orElse(0));

        // 3. Calificaciones por cuidador
        Map<CuidadorPerfil, List<Calificacion>> porCuidador = calificaciones.findByCreadaEnBetween(ini, fin).stream()
                .collect(Collectors.groupingBy(Calificacion::getCuidador));
        List<FilaCalificacion> filas = porCuidador.entrySet().stream()
                .map(e -> new FilaCalificacion(e.getKey().getUsuario().getNombre(), e.getValue().size(),
                        e.getValue().stream().mapToInt(Calificacion::getPuntaje).average().orElse(0),
                        e.getKey().isRequiereRevision()))
                .sorted(Comparator.comparingDouble(FilaCalificacion::promedio).reversed())
                .toList();
        model.addAttribute("filasCalificacion", filas);
        model.addAttribute("enRevision", cuidadores.countByRequiereRevisionTrue());

        // 4. Ingresos (solo pagos verificados)
        List<Pago> pagados = pagos.findByEstadoAndVerificadoEnBetween(EstadoPago.VERIFICADO, ini, fin);
        Map<MetodoPago, BigDecimal> porMetodo = new EnumMap<>(MetodoPago.class);
        for (MetodoPago mp : MetodoPago.values()) porMetodo.put(mp, BigDecimal.ZERO);
        pagados.forEach(pg -> porMetodo.merge(pg.getMetodo(), pg.getValor(), BigDecimal::add));
        model.addAttribute("ingresos", pagados.stream().map(Pago::getValor).reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("porMetodo", porMetodo);
        model.addAttribute("pagosVerificados", pagados.size());
        model.addAttribute("pagosPendientes", pagos.countByEstado(EstadoPago.REPORTADO));

        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("estados", EstadoTurno.values());
        return "admin/reportes";
    }
}
