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

/** HU-09: el Coordinador asigna turnos a cuidadores verificados, sin cruces y con descanso. */
@Controller
@RequestMapping("/coordinador/turnos")
public class CoordinadorTurnoController {

    /** Pestañas de la bandeja de turnos. */
    public enum Bandeja {
        POR_ASIGNAR("Por asignar", EnumSet.of(EstadoTurno.SOLICITADO)),
        ASIGNADOS("Asignados", EnumSet.of(EstadoTurno.ASIGNADO, EstadoTurno.CONFIRMADO)),
        EN_CURSO("En curso", EnumSet.of(EstadoTurno.EN_CURSO)),
        FINALIZADOS("Finalizados", EnumSet.of(EstadoTurno.FINALIZADO)),
        CANCELADOS("Cancelados", EnumSet.of(EstadoTurno.CANCELADO));

        private final String nombre;
        private final Set<EstadoTurno> estados;

        Bandeja(String nombre, Set<EstadoTurno> estados) {
            this.nombre = nombre;
            this.estados = estados;
        }

        public String getNombre() { return nombre; }
        public Set<EstadoTurno> getEstados() { return estados; }
    }

    /** Fila de la tabla de cuidadores al asignar: si está libre o con qué turno choca. */
    public record Opcion(CuidadorPerfil cuidador, Turno choque) {
        public CuidadorPerfil getCuidador() { return cuidador; }
        public Turno getChoque() { return choque; }
        public boolean isDisponible() { return choque == null; }
    }

    private final TurnoRepository turnos;
    private final CuidadorPerfilRepository cuidadores;
    private final EntradaBitacoraRepository bitacora;
    private final AlertaRepository alertas;
    private final PagoRepository pagos;
    private final CalificacionRepository calificaciones;
    private final MovimientoRepository movimientos;
    private final ReglasNegocio reglas;
    private final Clock reloj;

    public CoordinadorTurnoController(TurnoRepository turnos, CuidadorPerfilRepository cuidadores,
                                      EntradaBitacoraRepository bitacora, AlertaRepository alertas,
                                      PagoRepository pagos, CalificacionRepository calificaciones,
                                      MovimientoRepository movimientos, ReglasNegocio reglas, Clock reloj) {
        this.turnos = turnos;
        this.cuidadores = cuidadores;
        this.bitacora = bitacora;
        this.alertas = alertas;
        this.pagos = pagos;
        this.calificaciones = calificaciones;
        this.movimientos = movimientos;
        this.reglas = reglas;
        this.reloj = reloj;
    }

    @GetMapping
    public String bandeja(@RequestParam(defaultValue = "POR_ASIGNAR") Bandeja bandeja, Model model) {
        Map<Bandeja, Long> conteo = new EnumMap<>(Bandeja.class);
        for (Bandeja b : Bandeja.values()) {
            conteo.put(b, b.getEstados().stream().mapToLong(turnos::countByEstado).sum());
        }
        List<Turno> lista = turnos.findByEstadoInOrderByInicioAsc(bandeja.getEstados());
        if (bandeja == Bandeja.FINALIZADOS || bandeja == Bandeja.CANCELADOS) {
            lista = new ArrayList<>(lista);
            Collections.reverse(lista);
        }
        model.addAttribute("bandeja", bandeja);
        model.addAttribute("bandejas", Bandeja.values());
        model.addAttribute("conteo", conteo);
        model.addAttribute("turnos", lista);
        model.addAttribute("verificados", cuidadores.countByEstado(EstadoCuidador.VERIFICADO));
        return "coordinador/turnos";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        Turno t = turnos.conDetalle(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("t", t);
        List<EntradaBitacora> entradas = bitacora.findByTurnoOrderByIdAsc(t);
        model.addAttribute("entradas", entradas);
        model.addAttribute("corregidas", EntradaBitacora.corregidas(entradas));
        model.addAttribute("alertas", alertas.findByTurnoOrderByCreadaEnDesc(t));
        model.addAttribute("pago", pagos.findByTurno(t).orElse(null));
        model.addAttribute("calificacion", calificaciones.findByTurno(t).orElse(null));
        if (t.getEstado() == EstadoTurno.SOLICITADO || t.getEstado() == EstadoTurno.ASIGNADO) {
            List<Opcion> opciones = cuidadores.findByEstadoOrderByUsuarioNombreAsc(EstadoCuidador.VERIFICADO).stream()
                    .filter(c -> t.getCuidador() == null || !c.getId().equals(t.getCuidador().getId()))
                    .map(c -> new Opcion(c, turnos.choques(c, t, reglas.descansoMinimoHoras()).stream().findFirst().orElse(null)))
                    .sorted(Comparator.comparing((Opcion o) -> !o.isDisponible()))
                    .toList();
            model.addAttribute("opciones", opciones);
        }
        return "coordinador/turno-detalle";
    }

    /**
     * ADR-003: la validación y la asignación ocurren en una sola transacción y con la
     * fila del cuidador bloqueada (SELECT … FOR UPDATE), así dos coordinadores no pueden
     * asignarle turnos cruzados aunque lo intenten al mismo tiempo.
     */
    @PostMapping("/{id}/asignar")
    @Transactional
    public String asignar(@PathVariable Long id, @RequestParam Long cuidadorId, Principal p, RedirectAttributes ra) {
        try {
            Turno t = turnos.findById(id).orElseThrow(() -> new ReglaNegocioException("El turno no existe."));
            CuidadorPerfil c = cuidadores.bloquear(cuidadorId)
                    .orElseThrow(() -> new ReglaNegocioException("El cuidador no existe."));
            List<Turno> choques = turnos.choques(c, t, reglas.descansoMinimoHoras());
            if (!choques.isEmpty()) {
                throw new ReglaNegocioException(c.getUsuario().getNombre() + " tiene el turno " + choques.get(0).getHorario()
                        + " y debe descansar al menos " + reglas.descansoMinimoHoras() + " horas entre turnos (RN-02).");
            }
            t.asignar(c, p.getName(), LocalDateTime.now(reloj));
            turnos.save(t);
            movimientos.registrar(p.getName(), "ASIGNAR_TURNO", "Turno " + t.getId() + " a " + c.getUsuario().getCorreo());
            ra.addFlashAttribute("ok", "Turno asignado a " + c.getUsuario().getNombre()
                    + ". Queda pendiente de su confirmación.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/coordinador/turnos/" + id;
    }
}
