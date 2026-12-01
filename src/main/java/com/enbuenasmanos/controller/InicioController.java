package com.enbuenasmanos.controller;

import com.enbuenasmanos.model.CuidadorPerfil;
import com.enbuenasmanos.model.EstadoCuidador;
import com.enbuenasmanos.model.EstadoTurno;
import com.enbuenasmanos.model.Usuario;
import com.enbuenasmanos.repository.CalificacionRepository;
import com.enbuenasmanos.repository.CuidadorPerfilRepository;
import com.enbuenasmanos.repository.TurnoRepository;
import com.enbuenasmanos.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;

@Controller
public class InicioController {

    private final CuidadorPerfilRepository cuidadores;
    private final UsuarioRepository usuarios;
    private final TurnoRepository turnos;
    private final CalificacionRepository calificaciones;

    public InicioController(CuidadorPerfilRepository cuidadores, UsuarioRepository usuarios, TurnoRepository turnos,
                            CalificacionRepository calificaciones) {
        this.cuidadores = cuidadores;
        this.usuarios = usuarios;
        this.turnos = turnos;
        this.calificaciones = calificaciones;
    }

    @GetMapping("/")
    public String inicio(Model model) {
        model.addAttribute("verificados", cuidadores.countByEstado(EstadoCuidador.VERIFICADO));
        return "index";
    }

    @GetMapping("/login")
    public String login(Principal principal) {
        return principal != null ? "redirect:/panel" : "login";
    }

    /** Despues de iniciar sesion, cada rol va a su seccion. */
    @GetMapping("/panel")
    public String panel(Principal principal) {
        Usuario u = usuarios.findByCorreoIgnoreCase(principal.getName()).orElseThrow();
        return switch (u.getRol()) {
            case ADMIN -> "redirect:/admin/reportes";
            case COORDINADOR -> "redirect:/coordinador/turnos";
            case CUIDADOR -> "redirect:/cuidador/turnos";
            case FAMILIAR -> "redirect:/familiar/turnos";
        };
    }

    /** Vista publica del Visitante: solo nombre, formacion y experiencia, sin datos de salud. */
    @GetMapping("/cuidadores")
    public String cuidadoresPublicos(Model model) {
        model.addAttribute("cuidadores", cuidadores.findByEstadoOrderByUsuarioNombreAsc(EstadoCuidador.VERIFICADO));
        return "cuidadores";
    }

    /** Responde a cualquier método: un formulario (POST) con la sesión vencida también llega aquí. */
    @RequestMapping("/acceso-denegado")
    public String accesoDenegado(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return "acceso-denegado";
    }

    /** Hoja de vida pública de un cuidador verificado. Nunca muestra la cédula, el celular ni los archivos. */
    @GetMapping("/cuidadores/{id}")
    public String hojaDeVida(@PathVariable Long id, Model model) {
        CuidadorPerfil c = cuidadores.findByIdAndEstado(id, EstadoCuidador.VERIFICADO)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cuidador no encontrado"));
        model.addAttribute("c", c);
        model.addAttribute("turnosCompletados", turnos.countByCuidadorAndEstado(c, EstadoTurno.FINALIZADO));
        // HU-16: lo que dicen las familias (solo puntaje, comentario y fecha; nunca quién ni a quién cuidó)
        model.addAttribute("calificaciones", calificaciones.findByCuidadorOrderByCreadaEnDesc(c).stream().limit(5).toList());
        return "hoja-de-vida";
    }
}
