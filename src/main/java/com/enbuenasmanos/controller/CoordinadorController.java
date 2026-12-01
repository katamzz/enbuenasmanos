package com.enbuenasmanos.controller;

import com.enbuenasmanos.model.CuidadorPerfil;
import com.enbuenasmanos.model.Documento;
import com.enbuenasmanos.model.EstadoCuidador;
import com.enbuenasmanos.repository.CalificacionRepository;
import com.enbuenasmanos.repository.CuidadorPerfilRepository;
import com.enbuenasmanos.repository.DocumentoRepository;
import com.enbuenasmanos.repository.MovimientoRepository;
import org.springframework.http.HttpStatus;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** HU-07: el Coordinador verifica, rechaza o suspende a los cuidadores (RN-01). */
@Controller
@RequestMapping("/coordinador")
public class CoordinadorController {

    private final CuidadorPerfilRepository perfiles;
    private final DocumentoRepository documentos;
    private final CalificacionRepository calificaciones;
    private final MovimientoRepository movimientos;
    private final Clock reloj;

    public CoordinadorController(CuidadorPerfilRepository perfiles, DocumentoRepository documentos,
                                 CalificacionRepository calificaciones, MovimientoRepository movimientos, Clock reloj) {
        this.perfiles = perfiles;
        this.documentos = documentos;
        this.calificaciones = calificaciones;
        this.movimientos = movimientos;
        this.reloj = reloj;
    }

    private void cambiarEstado(CuidadorPerfil c, EstadoCuidador estado, String motivo, String actor) {
        c.cambiarEstado(estado, motivo, actor, LocalDateTime.now(reloj));
        perfiles.save(c);
        movimientos.registrar(actor, "CUIDADOR_" + estado.name(),
                c.getUsuario().getCorreo() + (motivo == null ? "" : " - " + motivo));
    }

    /** RN-01: un cuidador verificado con un documento vencido pasa a SUSPENDIDO. */
    private int suspenderVencidos() {
        int n = 0;
        for (CuidadorPerfil c : perfiles.findByEstadoOrderByUsuarioNombreAsc(EstadoCuidador.VERIFICADO)) {
            if (c.getDocumentos().stream().anyMatch(Documento::isVencido)) {
                cambiarEstado(c, EstadoCuidador.SUSPENDIDO, "Documento vencido", "sistema");
                n++;
            }
        }
        return n;
    }

    @GetMapping("/cuidadores")
    @Transactional
    public String lista(@RequestParam(defaultValue = "PENDIENTE") EstadoCuidador estado, Model model) {
        int suspendidos = suspenderVencidos();
        if (suspendidos > 0) {
            model.addAttribute("aviso", suspendidos + " cuidador(es) quedaron suspendidos por documentos vencidos.");
        }
        Map<EstadoCuidador, Long> conteo = new EnumMap<>(EstadoCuidador.class);
        for (EstadoCuidador e : EstadoCuidador.values()) conteo.put(e, perfiles.countByEstado(e));
        model.addAttribute("conteo", conteo);
        model.addAttribute("estado", estado);
        model.addAttribute("estados", EstadoCuidador.values());
        model.addAttribute("cuidadores", perfiles.findByEstadoOrderByUsuarioNombreAsc(estado));
        return "coordinador/cuidadores";
    }

    @GetMapping("/cuidadores/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        CuidadorPerfil c = perfiles.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("c", c);
        model.addAttribute("faltantes", c.faltantes());
        model.addAttribute("calificaciones", calificaciones.findByCuidadorOrderByCreadaEnDesc(c));
        return "coordinador/cuidador-detalle";
    }

    @PostMapping("/cuidadores/{id}/verificar")
    @Transactional
    public String verificar(@PathVariable Long id, Principal p, RedirectAttributes ra) {
        CuidadorPerfil c = perfiles.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        List<String> f = c.faltantes();
        if (!f.isEmpty()) {
            ra.addFlashAttribute("error", "No se puede verificar. Falta: " + String.join("; ", f));
        } else {
            cambiarEstado(c, EstadoCuidador.VERIFICADO, null, p.getName());
            ra.addFlashAttribute("ok", "Cuidador verificado. Ya puede recibir turnos.");
        }
        return "redirect:/coordinador/cuidadores/" + id;
    }

    @PostMapping("/cuidadores/{id}/rechazar")
    @Transactional
    public String rechazar(@PathVariable Long id, @RequestParam String motivo, Principal p, RedirectAttributes ra) {
        if (motivo == null || motivo.isBlank()) {
            ra.addFlashAttribute("error", "Escribe el motivo del rechazo");
        } else {
            cambiarEstado(perfiles.findById(id).orElseThrow(), EstadoCuidador.RECHAZADO, motivo.trim(), p.getName());
            ra.addFlashAttribute("ok", "Cuidador rechazado. Podrá corregir y subir documentos de nuevo.");
        }
        return "redirect:/coordinador/cuidadores/" + id;
    }

    @PostMapping("/cuidadores/{id}/suspender")
    @Transactional
    public String suspender(@PathVariable Long id, @RequestParam String motivo, Principal p, RedirectAttributes ra) {
        if (motivo == null || motivo.isBlank()) {
            ra.addFlashAttribute("error", "Escribe el motivo de la suspensión");
        } else {
            cambiarEstado(perfiles.findById(id).orElseThrow(), EstadoCuidador.SUSPENDIDO, motivo.trim(), p.getName());
            ra.addFlashAttribute("ok", "Cuidador suspendido.");
        }
        return "redirect:/coordinador/cuidadores/" + id;
    }

    @GetMapping("/documentos/{id}")
    public void ver(@PathVariable Long id, HttpServletResponse respuesta) throws IOException {
        Descargas.ver(documentos.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)), respuesta);
    }
}
