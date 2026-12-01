package com.enbuenasmanos.controller;

import com.enbuenasmanos.model.EstadoPago;
import com.enbuenasmanos.model.Rol;
import com.enbuenasmanos.model.Usuario;
import com.enbuenasmanos.repository.AlertaRepository;
import com.enbuenasmanos.repository.CuidadorPerfilRepository;
import com.enbuenasmanos.repository.PagoRepository;
import com.enbuenasmanos.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import java.security.Principal;

/**
 * Pone en todas las vistas el usuario con sesión (menú según su rol, HU-03)
 * y los contadores del menú del Sprint 3 (alertas, pagos y revisiones pendientes).
 */
@ControllerAdvice
public class GlobalAdvice {

    private final UsuarioRepository usuarios;
    private final AlertaRepository alertas;
    private final PagoRepository pagos;
    private final CuidadorPerfilRepository cuidadores;

    public GlobalAdvice(UsuarioRepository usuarios, AlertaRepository alertas, PagoRepository pagos,
                        CuidadorPerfilRepository cuidadores) {
        this.usuarios = usuarios;
        this.alertas = alertas;
        this.pagos = pagos;
        this.cuidadores = cuidadores;
    }

    @ModelAttribute
    public void datosComunes(Principal principal, Model model) {
        Usuario u = principal == null ? null : usuarios.findByCorreoIgnoreCase(principal.getName()).orElse(null);
        long alertasPendientes = 0, pagosPorVerificar = 0, enRevision = 0;
        if (u != null && u.getRol() == Rol.COORDINADOR) {
            alertasPendientes = alertas.countByAtendidaEnIsNull();
            pagosPorVerificar = pagos.countByEstado(EstadoPago.REPORTADO);
            enRevision = cuidadores.countByRequiereRevisionTrue();
        } else if (u != null && u.getRol() == Rol.FAMILIAR) {
            alertasPendientes = alertas.pendientesDelFamiliar(u);
        }
        model.addAttribute("usuarioActual", u);
        model.addAttribute("alertasPendientes", alertasPendientes);
        model.addAttribute("pagosPorVerificar", pagosPorVerificar);
        model.addAttribute("cuidadoresEnRevision", enRevision);
    }

    /** Ruta de la página, para marcar la opción activa del menú. */
    @ModelAttribute("rutaActual")
    public String rutaActual(HttpServletRequest request) {
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        return ruta.isEmpty() ? "/" : ruta;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String archivoMuyGrande() {
        return "redirect:/cuidador/perfil?grande";
    }
}
