package com.enbuenasmanos.controller;

import com.enbuenasmanos.model.CuidadorPerfil;
import com.enbuenasmanos.model.Documento;
import com.enbuenasmanos.model.EstadoTurno;
import com.enbuenasmanos.model.TipoItemHojaVida;
import com.enbuenasmanos.model.TipoDocumento;
import com.enbuenasmanos.model.Usuario;
import com.enbuenasmanos.repository.CalificacionRepository;
import com.enbuenasmanos.repository.CuidadorPerfilRepository;
import com.enbuenasmanos.repository.DocumentoRepository;
import com.enbuenasmanos.repository.MovimientoRepository;
import com.enbuenasmanos.repository.TurnoRepository;
import com.enbuenasmanos.repository.UsuarioRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.io.IOException;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;

/** HU-06: el cuidador completa su perfil y sube sus documentos para ser verificado. */
@Controller
@RequestMapping("/cuidador")
public class CuidadorController {

    private final UsuarioRepository usuarios;
    private final CuidadorPerfilRepository perfiles;
    private final DocumentoRepository documentos;
    private final TurnoRepository turnos;
    private final CalificacionRepository calificaciones;
    private final MovimientoRepository movimientos;
    private final Clock reloj;

    public CuidadorController(UsuarioRepository usuarios, CuidadorPerfilRepository perfiles,
                              DocumentoRepository documentos, TurnoRepository turnos,
                              CalificacionRepository calificaciones, MovimientoRepository movimientos, Clock reloj) {
        this.usuarios = usuarios;
        this.perfiles = perfiles;
        this.documentos = documentos;
        this.turnos = turnos;
        this.calificaciones = calificaciones;
        this.movimientos = movimientos;
        this.reloj = reloj;
    }

    private CuidadorPerfil miPerfil(Principal p) {
        Usuario u = usuarios.findByCorreoIgnoreCase(p.getName()).orElseThrow();
        return perfiles.findByUsuario(u).orElseGet(() -> {
            CuidadorPerfil nuevo = new CuidadorPerfil();
            nuevo.setUsuario(u);
            return perfiles.save(nuevo);
        });
    }

    @GetMapping("/perfil")
    public String perfil(Principal p, Model model) {
        CuidadorPerfil perfil = miPerfil(p);
        model.addAttribute("perfil", perfil);
        model.addAttribute("faltantes", perfil.faltantes());
        model.addAttribute("tipos", TipoDocumento.values());
        model.addAttribute("referenciasMinimas", CuidadorPerfil.REFERENCIAS_MINIMAS);
        model.addAttribute("tiposItem", TipoItemHojaVida.values());
        model.addAttribute("anioActual", LocalDate.now(reloj).getYear());
        return "cuidador/perfil";
    }

    @PostMapping("/perfil")
    @Transactional
    public String guardarPerfil(@RequestParam String cedula, @RequestParam String formacion,
                                @RequestParam(defaultValue = "0") int experienciaAnios,
                                Principal p, RedirectAttributes ra) {
        try {
            CuidadorPerfil perfil = miPerfil(p);
            perfil.actualizarPerfil(cedula, formacion, experienciaAnios);
            perfiles.save(perfil);
            ra.addFlashAttribute("ok", "Perfil guardado.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cuidador/perfil";
    }

    // ------------------------------------------------------------------ hoja de vida

    @PostMapping("/hoja-de-vida")
    @Transactional
    public String guardarHojaDeVida(@RequestParam(required = false) String perfilProfesional,
                                    @RequestParam(required = false) String ciudad,
                                    @RequestParam(required = false) String habilidades,
                                    @RequestParam(required = false) String idiomas,
                                    @RequestParam(required = false) String disponibilidad,
                                    Principal p, RedirectAttributes ra) {
        try {
            CuidadorPerfil perfil = miPerfil(p);
            perfil.actualizarHojaDeVida(perfilProfesional, ciudad, habilidades, idiomas, disponibilidad);
            perfiles.save(perfil);
            ra.addFlashAttribute("ok", "Hoja de vida guardada.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cuidador/perfil#hoja-de-vida";
    }

    @PostMapping("/hoja-de-vida/items")
    @Transactional
    public String agregarItem(@RequestParam(required = false) TipoItemHojaVida tipo,
                              @RequestParam(required = false) String titulo,
                              @RequestParam(required = false) String lugar,
                              @RequestParam(required = false) Integer anioInicio,
                              @RequestParam(required = false) Integer anioFin,
                              @RequestParam(required = false) String descripcion,
                              Principal p, RedirectAttributes ra) {
        try {
            CuidadorPerfil perfil = miPerfil(p);
            perfil.agregarItem(tipo, titulo, lugar, anioInicio, anioFin, descripcion, LocalDate.now(reloj).getYear());
            perfiles.save(perfil);
            ra.addFlashAttribute("ok", tipo.getNombre() + " agregada a tu hoja de vida.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cuidador/perfil#hoja-de-vida";
    }

    @PostMapping("/hoja-de-vida/items/{id}/eliminar")
    @Transactional
    public String eliminarItem(@PathVariable Long id, Principal p, RedirectAttributes ra) {
        try {
            CuidadorPerfil perfil = miPerfil(p);
            perfil.quitarItem(id);
            perfiles.save(perfil);
            ra.addFlashAttribute("ok", "Dato eliminado de tu hoja de vida.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cuidador/perfil#hoja-de-vida";
    }

    /** Vista previa de la hoja de vida tal como la verán las familias. */
    @GetMapping("/hoja-de-vida")
    public String vistaPrevia(Principal p, Model model) {
        CuidadorPerfil perfil = miPerfil(p);
        model.addAttribute("c", perfil);
        model.addAttribute("turnosCompletados", turnos.countByCuidadorAndEstado(perfil, EstadoTurno.FINALIZADO));
        model.addAttribute("vistaPrevia", true);
        model.addAttribute("calificaciones", calificaciones.findByCuidadorOrderByCreadaEnDesc(perfil).stream().limit(5).toList());
        return "hoja-de-vida";
    }

    @PostMapping("/documentos")
    @Transactional
    public String subir(@RequestParam TipoDocumento tipo, @RequestParam("archivo") MultipartFile archivo,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate vence,
                        Principal p, RedirectAttributes ra) {
        try {
            if (archivo == null || archivo.isEmpty()) throw new IllegalArgumentException("Elige un archivo");
            CuidadorPerfil perfil = miPerfil(p);
            Documento d = perfil.agregarDocumento(tipo, archivo.getOriginalFilename(), archivo.getContentType(),
                    archivo.getSize(), archivo.getBytes(), vence, LocalDate.now(reloj));
            perfiles.save(perfil);
            movimientos.registrar(perfil.getUsuario().getCorreo(), "SUBIR_DOCUMENTO", tipo.getNombre() + ": " + d.getNombreArchivo());
            ra.addFlashAttribute("ok", tipo.getNombre() + " subido correctamente.");
        } catch (IllegalArgumentException | IOException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cuidador/perfil";
    }

    @PostMapping("/documentos/{id}/eliminar")
    @Transactional
    public String eliminar(@PathVariable Long id, Principal p, RedirectAttributes ra) {
        try {
            CuidadorPerfil perfil = miPerfil(p);
            perfil.quitarDocumento(id);
            perfiles.save(perfil);
            ra.addFlashAttribute("ok", "Documento eliminado.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cuidador/perfil";
    }

    @GetMapping("/documentos/{id}")
    public void ver(@PathVariable Long id, Principal p, HttpServletResponse respuesta) throws IOException {
        CuidadorPerfil perfil = miPerfil(p);
        Documento d = documentos.findById(id)
                .filter(x -> x.getCuidador().getId().equals(perfil.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Descargas.ver(d, respuesta);
    }
}
