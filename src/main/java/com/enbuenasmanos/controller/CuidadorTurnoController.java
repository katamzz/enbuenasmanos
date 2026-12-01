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
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * HU-10 confirmar, llegada y salida; HU-11 escribir en la bitácora;
 * HU-15 (Sprint 3) reportar una novedad urgente.
 * Sin capa service: las reglas están en Turno y EntradaBitacora, y aquí se guardan con los repositorios.
 */
@Controller
@RequestMapping("/cuidador/turnos")
public class CuidadorTurnoController {

    private final UsuarioRepository usuarios;
    private final CuidadorPerfilRepository perfiles;
    private final TurnoRepository turnos;
    private final EntradaBitacoraRepository bitacora;
    private final AlertaRepository alertas;
    private final CalificacionRepository calificaciones;
    private final MovimientoRepository movimientos;
    private final ReglasNegocio reglas;
    private final Clock reloj;

    public CuidadorTurnoController(UsuarioRepository usuarios, CuidadorPerfilRepository perfiles, TurnoRepository turnos,
                                   EntradaBitacoraRepository bitacora, AlertaRepository alertas,
                                   CalificacionRepository calificaciones, MovimientoRepository movimientos,
                                   ReglasNegocio reglas, Clock reloj) {
        this.usuarios = usuarios;
        this.perfiles = perfiles;
        this.turnos = turnos;
        this.bitacora = bitacora;
        this.alertas = alertas;
        this.calificaciones = calificaciones;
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

    private CuidadorPerfil miPerfil(Usuario yo) {
        return perfiles.findByUsuario(yo).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /** El cuidador solo ve los turnos que tiene asignados. */
    private Turno miTurno(Long id, Usuario yo) {
        return turnos.delCuidador(id, miPerfil(yo))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Turno no encontrado"));
    }

    @GetMapping
    public String agenda(Principal p, Model model) {
        CuidadorPerfil perfil = miPerfil(yo(p));
        List<Turno> todos = turnos.delCuidador(perfil);
        LocalDateTime ahora = ahora();
        model.addAttribute("perfil", perfil);
        model.addAttribute("enCurso", todos.stream().filter(t -> t.getEstado() == EstadoTurno.EN_CURSO).toList());
        model.addAttribute("proximos", todos.stream()
                .filter(t -> t.getEstado() == EstadoTurno.ASIGNADO || t.getEstado() == EstadoTurno.CONFIRMADO).toList());
        model.addAttribute("historial", todos.stream()
                .filter(t -> t.getEstado() == EstadoTurno.FINALIZADO || t.getEstado() == EstadoTurno.CANCELADO)
                .sorted((a, b) -> b.getInicio().compareTo(a.getInicio())).toList());
        // Ids de los turnos en los que ya se puede registrar la llegada
        Set<Long> puedenLlegar = todos.stream()
                .filter(t -> t.puedeLlegar(ahora, reglas.llegadaAnticipadaMinutos()))
                .map(Turno::getId).collect(Collectors.toSet());
        model.addAttribute("puedenLlegar", puedenLlegar);
        model.addAttribute("misCalificaciones", calificaciones.findByCuidadorOrderByCreadaEnDesc(perfil).stream().limit(5).toList());
        return "cuidador/turnos";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Principal p, Model model) {
        Turno t = miTurno(id, yo(p));
        model.addAttribute("t", t);
        List<EntradaBitacora> entradas = bitacora.findByTurnoOrderByIdAsc(t);
        model.addAttribute("entradas", entradas);
        model.addAttribute("corregidas", EntradaBitacora.corregidas(entradas));
        model.addAttribute("tipos", TipoEntrada.values());
        model.addAttribute("puedeLlegar", t.puedeLlegar(ahora(), reglas.llegadaAnticipadaMinutos()));
        model.addAttribute("alertas", alertas.findByTurnoOrderByCreadaEnDesc(t));
        return "cuidador/turno-detalle";
    }

    @PostMapping("/{id}/confirmar")
    @Transactional
    public String confirmar(@PathVariable Long id, Principal p, RedirectAttributes ra) {
        Usuario yo = yo(p);
        try {
            Turno t = miTurno(id, yo);
            t.confirmar(ahora());
            turnos.save(t);
            movimientos.registrar(yo.getCorreo(), "CONFIRMAR_TURNO", "Turno " + t.getId());
            ra.addFlashAttribute("ok", "Turno confirmado. La familia ya lo puede ver.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cuidador/turnos/" + id;
    }

    @PostMapping("/{id}/llegada")
    @Transactional
    public String llegada(@PathVariable Long id, Principal p, RedirectAttributes ra) {
        Usuario yo = yo(p);
        try {
            Turno t = miTurno(id, yo);
            t.registrarLlegada(ahora(), reglas.llegadaAnticipadaMinutos());
            turnos.save(t);
            movimientos.registrar(yo.getCorreo(), "LLEGADA_TURNO", "Turno " + t.getId());
            ra.addFlashAttribute("ok", "Llegada registrada. Ya puedes escribir en la bitácora.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cuidador/turnos/" + id;
    }

    @PostMapping("/{id}/salida")
    @Transactional
    public String salida(@PathVariable Long id, Principal p, RedirectAttributes ra) {
        Usuario yo = yo(p);
        try {
            Turno t = miTurno(id, yo);
            t.registrarSalida(ahora());
            turnos.save(t);
            movimientos.registrar(yo.getCorreo(), "SALIDA_TURNO", "Turno " + t.getId());
            ra.addFlashAttribute("ok", "Salida registrada. El turno quedó finalizado.");
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cuidador/turnos/" + id;
    }

    /**
     * HU-11: nueva entrada de la bitácora (RN-04 y RN-06 los valida la entidad).
     * HU-15 / RN-07: si es una novedad urgente, se crea de inmediato la alerta.
     */
    @PostMapping("/{id}/bitacora")
    @Transactional
    public String escribir(@PathVariable Long id, @RequestParam(required = false) TipoEntrada tipo,
                           @RequestParam(required = false) Long medicamentoId,
                           @RequestParam(required = false) String descripcion,
                           @RequestParam(required = false) Long corrigeA,
                           @RequestParam(defaultValue = "false") boolean urgente,
                           Principal p, RedirectAttributes ra) {
        Usuario yo = yo(p);
        try {
            Turno t = miTurno(id, yo);
            EntradaBitacora corrige = null;
            if (corrigeA != null) {
                corrige = bitacora.findByIdAndTurno(corrigeA, t)
                        .orElseThrow(() -> new ReglaNegocioException("La entrada que quieres corregir no es de este turno."));
            }
            EntradaBitacora e = bitacora.save(
                    EntradaBitacora.nueva(t, yo, tipo, medicamentoId, descripcion, corrige, urgente, ahora()));
            movimientos.registrar(yo.getCorreo(), corrige == null ? "ENTRADA_BITACORA" : "CORRECCION_BITACORA",
                    "Turno " + t.getId() + " · " + tipo.getNombre() + (e.isUrgente() ? " · URGENTE" : ""));
            if (e.isUrgente()) {
                alertas.save(Alerta.novedadUrgente(t, e, ahora()));
                movimientos.registrar(yo.getCorreo(), "ALERTA_URGENTE", "Turno " + t.getId());
                ra.addFlashAttribute("ok", "Novedad urgente enviada. La familia y la coordinación ya recibieron la alerta.");
            } else {
                ra.addFlashAttribute("ok", corrige == null ? "Entrada registrada. La familia ya la puede ver." : "Corrección registrada.");
            }
        } catch (ReglaNegocioException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cuidador/turnos/" + id + "#bitacora";
    }
}
