package com.enbuenasmanos.controller;

import com.enbuenasmanos.config.ReglasNegocio;
import com.enbuenasmanos.excepcion.ReglaNegocioException;
import com.enbuenasmanos.model.*;
import com.enbuenasmanos.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Sprint 3 del Coordinador:
 * HU-14/15 atender alertas, HU-16 revisar cuidadores mal calificados y HU-17 registrar y verificar pagos.
 */
@Controller
@RequestMapping("/coordinador")
public class CoordinadorSeguimientoController {

    private final AlertaRepository alertas;
    private final PagoRepository pagos;
    private final TurnoRepository turnos;
    private final CuidadorPerfilRepository cuidadores;
    private final CalificacionRepository calificaciones;
    private final MovimientoRepository movimientos;
    private final ReglasNegocio reglas;
    private final Clock reloj;

    public CoordinadorSeguimientoController(AlertaRepository alertas, PagoRepository pagos, TurnoRepository turnos,
                                            CuidadorPerfilRepository cuidadores, CalificacionRepository calificaciones,
                                            MovimientoRepository movimientos, ReglasNegocio reglas, Clock reloj) {
        this.alertas = alertas;
        this.pagos = pagos;
        this.turnos = turnos;
        this.cuidadores = cuidadores;
        this.calificaciones = calificaciones;
        this.movimientos = movimientos;
        this.reglas = reglas;
        this.reloj = reloj;
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj);
    }

    // ------------------------------------------------------------------ HU-14 / HU-15 alertas

    @GetMapping("/alertas")
    public String alertas(Model model) {
        model.addAttribute("pendientes", alertas.findByAtendidaEnIsNullOrderByCreadaEnDesc());
        model.addAttribute("atendidas", alertas.findTop30ByAtendidaEnIsNotNullOrderByAtendidaEnDesc());
        model.addAttribute("minutosDosis", reglas.alertaMedicamentoMinutos());
        return "coordinador/alertas";
    }

    @PostMapping("/alertas/{id}/atender")
    @Transactional
    public String atender(@PathVariable Long id, @RequestParam(required = false) String nota,
                          Principal p, RedirectAttributes ra) {
        Alerta a = alertas.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!a.isPendiente()) {
            ra.addFlashAttribute("error", "Esa alerta ya fue atendida por " + a.getAtendidaPor() + ".");
        } else {
            a.atender(p.getName(), nota, ahora());
            alertas.save(a);
            movimientos.registrar(p.getName(), "ATENDER_ALERTA", a.getTipo().getNombre() + " · turno " + a.getTurno().getId());
            ra.addFlashAttribute("ok", "Alerta marcada como atendida.");
        }
        return "redirect:/coordinador/alertas";
    }

    // ------------------------------------------------------------------ HU-16 revisiones (RN-08)

    @GetMapping("/revisiones")
    public String revisiones(Model model) {
        List<CuidadorPerfil> lista = cuidadores.findByRequiereRevisionTrueOrderByUsuarioNombreAsc();
        Map<Long, List<Calificacion>> ultimas = new HashMap<>();
        for (CuidadorPerfil c : lista) ultimas.put(c.getId(), calificaciones.findTop5ByCuidadorOrderByCreadaEnDesc(c));
        model.addAttribute("cuidadores", lista);
        model.addAttribute("ultimas", ultimas);
        model.addAttribute("minima", reglas.calificacionMinima());
        return "coordinador/revisiones";
    }

    /** El Coordinador habló con el cuidador: lo mantiene (quita la marca) o lo suspende. */
    @PostMapping("/revisiones/{id}")
    @Transactional
    public String resolverRevision(@PathVariable Long id, @RequestParam String decision,
                                   @RequestParam(required = false) String nota, Principal p, RedirectAttributes ra) {
        CuidadorPerfil c = cuidadores.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (nota == null || nota.isBlank()) {
            ra.addFlashAttribute("error", "Escribe qué se habló con el cuidador.");
            return "redirect:/coordinador/revisiones";
        }
        c.setRequiereRevision(false);
        if ("suspender".equals(decision)) {
            c.cambiarEstado(EstadoCuidador.SUSPENDIDO, "Calificaciones bajas: " + nota.trim(), p.getName(), ahora());
            movimientos.registrar(p.getName(), "CUIDADOR_SUSPENDIDO", c.getUsuario().getCorreo() + " - calificaciones bajas");
            ra.addFlashAttribute("ok", c.getUsuario().getNombre() + " quedó suspendido.");
        } else {
            movimientos.registrar(p.getName(), "REVISION_CUIDADOR", c.getUsuario().getCorreo() + " - " + nota.trim());
            ra.addFlashAttribute("ok", "Revisión registrada. " + c.getUsuario().getNombre() + " sigue activo.");
        }
        cuidadores.save(c);
        return "redirect:/coordinador/revisiones";
    }

    // ------------------------------------------------------------------ HU-17 pagos (RN-09)

    @GetMapping("/pagos")
    public String pagos(Model model) {
        Map<Long, Pago> porTurno = pagos.findAll().stream()
                .collect(Collectors.toMap(pg -> pg.getTurno().getId(), pg -> pg));
        // Turnos que ya se deben cobrar y todavía no tienen pago verificado ni reportado
        List<Turno> porCobrar = Stream.concat(turnos.findByEstado(EstadoTurno.FINALIZADO).stream(),
                        turnos.findByEstado(EstadoTurno.CANCELADO).stream().filter(Turno::isCancelacionConCosto))
                .filter(t -> t.getValor() != null)
                .filter(t -> {
                    Pago pg = porTurno.get(t.getId());
                    return pg == null || pg.getEstado() == EstadoPago.RECHAZADO;
                })
                .sorted(Comparator.comparing(Turno::getInicio))
                .toList();
        Map<Long, java.math.BigDecimal> valores = new HashMap<>();
        porCobrar.forEach(t -> valores.put(t.getId(), Pago.valorACobrar(t, reglas.porcentajeCancelacion())));
        model.addAttribute("porVerificar", pagos.findByEstadoOrderByReportadoEnAsc(EstadoPago.REPORTADO));
        model.addAttribute("porCobrar", porCobrar);
        model.addAttribute("valores", valores);
        model.addAttribute("pagados", pagos.findTop30ByEstadoOrderByVerificadoEnDesc(EstadoPago.VERIFICADO));
        return "coordinador/pagos";
    }

    @PostMapping("/pagos/efectivo")
    @Transactional
    public String efectivo(@RequestParam Long turnoId, Principal p, RedirectAttributes ra) {
        try {
            Turno t = turnos.findById(turnoId).orElseThrow(() -> new ReglaNegocioException("El turno no existe."));
            Pago pago = pagos.findByTurno(t).orElseGet(Pago::new);
            pago.registrarEfectivo(t, Pago.valorACobrar(t, reglas.porcentajeCancelacion()), p.getName(), ahora());
            pagos.save(pago);
            movimientos.registrar(p.getName(), "PAGO_EFECTIVO", "Turno " + t.getId() + " · $" + pago.getValor());
            ra.addFlashAttribute("ok", "Pago en efectivo registrado.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/coordinador/pagos";
    }

    @PostMapping("/pagos/{id}/verificar")
    @Transactional
    public String verificar(@PathVariable Long id, @RequestParam boolean aprobado,
                            @RequestParam(required = false) String motivo, Principal p, RedirectAttributes ra) {
        try {
            Pago pago = pagos.findById(id).orElseThrow(() -> new ReglaNegocioException("El pago no existe."));
            pago.verificar(aprobado, p.getName(), motivo, ahora());
            pagos.save(pago);
            movimientos.registrar(p.getName(), aprobado ? "PAGO_VERIFICADO" : "PAGO_RECHAZADO",
                    "Turno " + pago.getTurno().getId() + " · Nequi " + pago.getReferencia());
            ra.addFlashAttribute("ok", aprobado ? "Pago verificado." : "Pago rechazado. La familia verá el motivo.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/coordinador/pagos";
    }
}
