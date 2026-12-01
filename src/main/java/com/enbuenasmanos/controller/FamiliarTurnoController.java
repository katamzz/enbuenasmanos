package com.enbuenasmanos.controller;

import com.enbuenasmanos.config.ReglasNegocio;
import com.enbuenasmanos.dto.SolicitudTurnoForm;
import com.enbuenasmanos.excepcion.ReglaNegocioException;
import com.enbuenasmanos.model.*;
import com.enbuenasmanos.repository.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * HU-08 solicitar, HU-13 cancelar y HU-12 ver la bitácora en tiempo real.
 * Sprint 3: HU-14/15 ver las alertas, HU-16 calificar al cuidador y HU-17 reportar el pago por Nequi.
 */
@Controller
@RequestMapping("/familiar")
public class FamiliarTurnoController {

    private final TurnoRepository turnos;
    private final AdultoMayorRepository adultos;
    private final UsuarioRepository usuarios;
    private final EntradaBitacoraRepository bitacora;
    private final AlertaRepository alertas;
    private final CalificacionRepository calificaciones;
    private final CuidadorPerfilRepository cuidadores;
    private final PagoRepository pagos;
    private final TarifaRepository tarifas;
    private final MovimientoRepository movimientos;
    private final ReglasNegocio reglas;
    private final Clock reloj;

    public FamiliarTurnoController(TurnoRepository turnos, AdultoMayorRepository adultos, UsuarioRepository usuarios,
                                   EntradaBitacoraRepository bitacora, AlertaRepository alertas,
                                   CalificacionRepository calificaciones, CuidadorPerfilRepository cuidadores,
                                   PagoRepository pagos, TarifaRepository tarifas, MovimientoRepository movimientos,
                                   ReglasNegocio reglas, Clock reloj) {
        this.turnos = turnos;
        this.adultos = adultos;
        this.usuarios = usuarios;
        this.bitacora = bitacora;
        this.alertas = alertas;
        this.calificaciones = calificaciones;
        this.cuidadores = cuidadores;
        this.pagos = pagos;
        this.tarifas = tarifas;
        this.movimientos = movimientos;
        this.reglas = reglas;
        this.reloj = reloj;
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj);
    }

    private Usuario yo(Principal p) {
        return usuarios.findByCorreoIgnoreCase(p.getName()).orElseThrow();
    }

    /** RN-10: el familiar solo ve los turnos de sus adultos mayores. */
    private Turno miTurno(Long id, Usuario yo) {
        return turnos.delFamiliar(id, yo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Turno no encontrado"));
    }

    @GetMapping("/turnos")
    public String lista(Principal p, Model model) {
        Usuario yo = yo(p);
        List<Turno> todos = turnos.delFamiliar(yo);
        // Activos del más próximo al más lejano; historial del más reciente al más antiguo
        model.addAttribute("activos", todos.stream()
                .filter(t -> t.getEstado() != EstadoTurno.FINALIZADO && t.getEstado() != EstadoTurno.CANCELADO)
                .sorted(Comparator.comparing(Turno::getInicio)).toList());
        model.addAttribute("historial", todos.stream()
                .filter(t -> t.getEstado() == EstadoTurno.FINALIZADO || t.getEstado() == EstadoTurno.CANCELADO)
                .toList());
        model.addAttribute("tieneAdultos", !adultos.findByFamiliarOrderByNombreAsc(yo).isEmpty());
        return "familiar/turnos";
    }

    @GetMapping("/turnos/nuevo")
    public String nuevo(@RequestParam(required = false) Long adulto, Principal p, Model model, RedirectAttributes ra) {
        List<AdultoMayor> mios = adultos.findByFamiliarOrderByNombreAsc(yo(p));
        if (mios.isEmpty()) {
            ra.addFlashAttribute("error", "Primero crea la ficha del adulto mayor.");
            return "redirect:/familiar/adultos/nuevo";
        }
        SolicitudTurnoForm form = new SolicitudTurnoForm();
        form.setAdultoId(adulto != null ? adulto : mios.get(0).getId());
        form.setFecha(LocalDate.now(reloj).plusDays(1));
        model.addAttribute("form", form);
        prepararFormulario(model, mios);
        return "familiar/turno-form";
    }

    /** HU-08: las reglas (duración y anticipación) las valida Turno.solicitar. */
    @PostMapping("/turnos")
    @Transactional
    public String solicitar(@Valid @ModelAttribute("form") SolicitudTurnoForm form, BindingResult br,
                            Principal p, Model model, RedirectAttributes ra) {
        Usuario yo = yo(p);
        List<AdultoMayor> mios = adultos.findByFamiliarOrderByNombreAsc(yo);
        if (!br.hasErrors()) {
            try {
                AdultoMayor a = adultos.findByIdAndFamiliar(form.getAdultoId(), yo)
                        .orElseThrow(() -> new ReglaNegocioException("Elige uno de tus adultos mayores."));
                Turno t = Turno.solicitar(a, yo, form.getFecha().atTime(form.getHora()), form.getDuracionHoras(),
                        form.getIndicaciones(), ahora(), reglas.anticipacionMinimaHoras());
                t.setValor(tarifas.valorPara(form.getDuracionHoras()));
                turnos.save(t);
                movimientos.registrar(yo.getCorreo(), "SOLICITAR_TURNO",
                        "Turno " + t.getId() + " de " + t.getDuracionHoras() + " h para " + a.getNombre());
                ra.addFlashAttribute("ok", "Turno solicitado. El coordinador le asignará un cuidador verificado.");
                return "redirect:/familiar/turnos/" + t.getId();
            } catch (ReglaNegocioException e) {
                model.addAttribute("error", e.getMessage());
            }
        }
        prepararFormulario(model, mios);
        return "familiar/turno-form";
    }

    private void prepararFormulario(Model model, List<AdultoMayor> mios) {
        model.addAttribute("adultos", mios);
        model.addAttribute("duraciones", List.of(4, 8, 12));
        model.addAttribute("anticipacion", reglas.anticipacionMinimaHoras());
        model.addAttribute("hoy", LocalDate.now(reloj));
        model.addAttribute("tarifas", tarifas.findAllByOrderByDuracionHorasAsc());
    }

    @GetMapping("/turnos/{id}")
    public String detalle(@PathVariable Long id, Principal p, Model model) {
        Turno t = miTurno(id, yo(p));
        model.addAttribute("t", t);
        List<EntradaBitacora> entradas = bitacora.findByTurnoOrderByIdAsc(t);
        model.addAttribute("entradas", entradas);
        model.addAttribute("corregidas", EntradaBitacora.corregidas(entradas));
        model.addAttribute("sinCosto", t.cancelacionSinCosto(ahora(), reglas.cancelacionSinCostoHoras()));
        model.addAttribute("horasCancelacion", reglas.cancelacionSinCostoHoras());
        model.addAttribute("refresco", reglas.refrescoBitacoraSegundos());
        // Sprint 3
        model.addAttribute("alertas", alertas.findByTurnoOrderByCreadaEnDesc(t));
        model.addAttribute("calificacion", calificaciones.findByTurno(t).orElse(null));
        model.addAttribute("pago", pagos.findByTurno(t).orElse(null));
        boolean cobrable = t.getEstado() == EstadoTurno.FINALIZADO
                || (t.getEstado() == EstadoTurno.CANCELADO && t.isCancelacionConCosto());
        model.addAttribute("cobrable", cobrable && t.getValor() != null);
        model.addAttribute("aPagar", cobrable && t.getValor() != null ? Pago.valorACobrar(t, reglas.porcentajeCancelacion()) : null);
        model.addAttribute("porcentajeCancelacion", reglas.porcentajeCancelacion());
        return "familiar/turno-detalle";
    }

    @PostMapping("/turnos/{id}/cancelar")
    @Transactional
    public String cancelar(@PathVariable Long id, @RequestParam(required = false) String motivo,
                           Principal p, RedirectAttributes ra) {
        Usuario yo = yo(p);
        try {
            Turno t = miTurno(id, yo);
            t.cancelar(ahora(), reglas.cancelacionSinCostoHoras(), motivo);
            turnos.save(t);
            movimientos.registrar(yo.getCorreo(), "CANCELAR_TURNO",
                    "Turno " + t.getId() + (t.isCancelacionConCosto() ? " (con costo)" : " (sin costo)"));
            ra.addFlashAttribute("ok", t.isCancelacionConCosto()
                    ? "Turno cancelado. Como faltaban menos de " + reglas.cancelacionSinCostoHoras()
                      + " horas, se cobra el " + reglas.porcentajeCancelacion() + " % del turno."
                    : "Turno cancelado sin costo.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/familiar/turnos/" + id;
    }

    // =====================================================================
    //  Sprint 3
    // =====================================================================

    /** HU-14 y HU-15: alertas de los adultos mayores de la familia. */
    @GetMapping("/alertas")
    public String alertas(Principal p, Model model) {
        model.addAttribute("alertas", alertas.delFamiliar(yo(p)));
        return "familiar/alertas";
    }

    /**
     * HU-16 / RN-08: una calificación de 1 a 5 por turno finalizado. Si el promedio de las
     * últimas cinco del cuidador queda por debajo del mínimo, pasa a revisión del Coordinador.
     */
    @PostMapping("/turnos/{id}/calificar")
    @Transactional
    public String calificar(@PathVariable Long id, @RequestParam(required = false) Integer puntaje,
                            @RequestParam(required = false) String comentario, Principal p, RedirectAttributes ra) {
        Usuario yo = yo(p);
        try {
            Turno t = miTurno(id, yo);
            if (calificaciones.existsByTurno(t)) throw new ReglaNegocioException("Ya calificaste este turno.");
            Calificacion c = calificaciones.save(Calificacion.de(t, yo, puntaje, comentario, ahora()));
            CuidadorPerfil cuidador = cuidadores.findById(c.getCuidador().getId()).orElseThrow();
            boolean revision = actualizarPromedios(cuidador);
            movimientos.registrar(yo.getCorreo(), "CALIFICAR_CUIDADOR",
                    cuidador.getUsuario().getCorreo() + " · " + puntaje + " estrellas · turno " + t.getId());
            if (revision) {
                movimientos.registrar("sistema", "CUIDADOR_A_REVISION", cuidador.getUsuario().getCorreo());
            }
            ra.addFlashAttribute("ok", "¡Gracias! Tu calificación ayuda a otras familias.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/familiar/turnos/" + id;
    }

    /** Recalcula el promedio general y revisa el de las últimas cinco (RN-08). Devuelve true si pasó a revisión. */
    private boolean actualizarPromedios(CuidadorPerfil c) {
        List<Calificacion> todas = calificaciones.findByCuidador(c);
        double promedio = todas.stream().mapToInt(Calificacion::getPuntaje).average().orElse(0);
        c.setTotalCalificaciones(todas.size());
        c.setCalificacionPromedio(BigDecimal.valueOf(promedio).setScale(2, RoundingMode.HALF_UP));
        double ultimas = calificaciones.findTop5ByCuidadorOrderByCreadaEnDesc(c).stream()
                .mapToInt(Calificacion::getPuntaje).average().orElse(5);
        boolean pasaARevision = ultimas < reglas.calificacionMinima() && !c.isRequiereRevision();
        if (ultimas < reglas.calificacionMinima()) c.setRequiereRevision(true);
        cuidadores.save(c);
        return pasaARevision;
    }

    /** HU-17 / RN-09: la familia reporta el pago por Nequi con su referencia; el Coordinador lo verifica. */
    @PostMapping("/turnos/{id}/pago")
    @Transactional
    public String reportarPago(@PathVariable Long id, @RequestParam(required = false) String referencia,
                               Principal p, RedirectAttributes ra) {
        Usuario yo = yo(p);
        try {
            Turno t = miTurno(id, yo);
            BigDecimal valor = Pago.valorACobrar(t, reglas.porcentajeCancelacion());
            Pago pago = pagos.findByTurno(t).orElseGet(Pago::new);
            pago.reportarNequi(t, referencia, valor, ahora());
            pagos.save(pago);
            movimientos.registrar(yo.getCorreo(), "REPORTAR_PAGO", "Turno " + t.getId() + " · Nequi " + pago.getReferencia());
            ra.addFlashAttribute("ok", "Pago reportado. El Coordinador verificará la referencia en Nequi.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/familiar/turnos/" + id;
    }
}
