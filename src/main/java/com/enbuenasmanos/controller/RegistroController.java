package com.enbuenasmanos.controller;

import com.enbuenasmanos.dto.RegistroForm;
import com.enbuenasmanos.model.CuidadorPerfil;
import com.enbuenasmanos.model.Rol;
import com.enbuenasmanos.model.Usuario;
import com.enbuenasmanos.repository.CuidadorPerfilRepository;
import com.enbuenasmanos.repository.MovimientoRepository;
import com.enbuenasmanos.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDateTime;

/** HU-01 (familiar) y HU-06 (cuidador): registro con consentimiento de datos. */
@Controller
@RequestMapping("/registro")
public class RegistroController {

    private final UsuarioRepository usuarios;
    private final CuidadorPerfilRepository cuidadores;
    private final MovimientoRepository movimientos;
    private final PasswordEncoder encoder;
    private final Clock reloj;

    public RegistroController(UsuarioRepository usuarios, CuidadorPerfilRepository cuidadores,
                              MovimientoRepository movimientos, PasswordEncoder encoder, Clock reloj) {
        this.usuarios = usuarios;
        this.cuidadores = cuidadores;
        this.movimientos = movimientos;
        this.encoder = encoder;
        this.reloj = reloj;
    }

    @GetMapping
    public String formFamiliar(Model model) {
        return mostrar(model, new RegistroForm(), Rol.FAMILIAR);
    }

    @GetMapping("/cuidador")
    public String formCuidador(Model model) {
        return mostrar(model, new RegistroForm(), Rol.CUIDADOR);
    }

    @PostMapping
    @Transactional
    public String registrarFamiliar(@Valid @ModelAttribute("form") RegistroForm form, BindingResult br, Model model) {
        return registrar(form, br, model, Rol.FAMILIAR);
    }

    @PostMapping("/cuidador")
    @Transactional
    public String registrarCuidador(@Valid @ModelAttribute("form") RegistroForm form, BindingResult br, Model model) {
        return registrar(form, br, model, Rol.CUIDADOR);
    }

    /** Solo FAMILIAR y CUIDADOR se registran solos; Admin y Coordinador los crea el Administrador. */
    private String registrar(RegistroForm form, BindingResult br, Model model, Rol rol) {
        if (!form.passwordsCoinciden()) {
            br.rejectValue("confirmacion", "noCoincide", "Las contraseñas no coinciden");
        }
        if (form.getCorreo() != null && usuarios.existsByCorreoIgnoreCase(form.getCorreo().trim())) {
            br.rejectValue("correo", "enUso", "Ya hay una cuenta con ese correo");
        }
        if (br.hasErrors()) {
            return mostrar(model, form, rol);
        }
        Usuario u = usuarios.save(Usuario.nuevo(form.getNombre(), form.getCorreo(), form.getCelular(),
                encoder.encode(form.getPassword()), rol, LocalDateTime.now(reloj)));
        if (rol == Rol.CUIDADOR) {
            CuidadorPerfil perfil = new CuidadorPerfil();
            perfil.setUsuario(u);
            cuidadores.save(perfil);
        }
        movimientos.registrar(u.getCorreo(), "REGISTRO", "Se registró como " + rol.getNombre() + " y aceptó el tratamiento de datos");
        return "redirect:/login?registrado";
    }

    private String mostrar(Model model, RegistroForm form, Rol rol) {
        model.addAttribute("form", form);
        model.addAttribute("rol", rol);
        model.addAttribute("accion", rol == Rol.CUIDADOR ? "/registro/cuidador" : "/registro");
        return "registro";
    }
}
