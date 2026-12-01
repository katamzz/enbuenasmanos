package com.enbuenasmanos.controller;

import com.enbuenasmanos.model.AdultoMayor;
import com.enbuenasmanos.model.Medicamento;
import com.enbuenasmanos.model.Usuario;
import com.enbuenasmanos.repository.AdultoMayorRepository;
import com.enbuenasmanos.repository.MovimientoRepository;
import com.enbuenasmanos.repository.UsuarioRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * HU-04 y HU-05: ficha del adulto mayor y sus medicamentos.
 * RN-10: la familia abre la ficha con su PIN; queda abierta unos minutos y se cierra sola.
 */
@Controller
@RequestMapping("/familiar")
public class FamiliarController {

    private final AdultoMayorRepository adultos;
    private final UsuarioRepository usuarios;
    private static final String ATRIBUTO_SESION = "fichasAbiertas";

    private final MovimientoRepository auditoria;
    private final PasswordEncoder encoder;
    private final Clock reloj;
    private final int minutosAbierta;
    private final int intentosMaximos;
    private final int minutosBloqueo;

    public FamiliarController(AdultoMayorRepository adultos, UsuarioRepository usuarios,
                              MovimientoRepository auditoria, PasswordEncoder encoder, Clock reloj,
                              @Value("${ebm.ficha.minutos-abierta:10}") int minutosAbierta,
                              @Value("${ebm.ficha.intentos-maximos:5}") int intentosMaximos,
                              @Value("${ebm.ficha.minutos-bloqueo:15}") int minutosBloqueo) {
        this.adultos = adultos;
        this.usuarios = usuarios;
        this.auditoria = auditoria;
        this.encoder = encoder;
        this.reloj = reloj;
        this.minutosAbierta = minutosAbierta;
        this.intentosMaximos = intentosMaximos;
        this.minutosBloqueo = minutosBloqueo;
    }

    // ---------------------------------------------------------------- PIN de la ficha
    // La familia escribe el PIN para abrir la ficha; queda abierta unos minutos en su sesión.
    // Tras varios intentos fallidos la ficha se bloquea un tiempo.

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj);
    }

    /** Guarda el PIN cifrado con BCrypt y reinicia los intentos. */
    private void asignarPin(AdultoMayor a, String pin) {
        a.setPinHash(encoder.encode(pin));
        a.setPinIntentos(0);
        a.setPinBloqueadoHasta(null);
    }

    private void guardarPin(AdultoMayor a, String pin, Usuario actor, HttpSession sesion, String accion) {
        asignarPin(a, pin);
        adultos.save(a);
        marcarAbierta(sesion, a);
        auditoria.registrar(actor.getCorreo(), accion, "Ficha de " + a.getNombre());
    }

    /** Minutos que faltan para poder volver a intentar, o 0 si no está bloqueada. */
    private long minutosBloqueada(AdultoMayor a) {
        if (a.getPinBloqueadoHasta() == null || !ahora().isBefore(a.getPinBloqueadoHasta())) return 0;
        return Math.max(1, Duration.between(ahora(), a.getPinBloqueadoHasta()).toMinutes() + 1);
    }

    @SuppressWarnings("unchecked")
    private Map<Long, LocalDateTime> fichasAbiertas(HttpSession sesion) {
        Object valor = sesion.getAttribute(ATRIBUTO_SESION);
        if (valor instanceof Map<?, ?> m) return (Map<Long, LocalDateTime>) m;
        Map<Long, LocalDateTime> nuevo = new HashMap<>();
        sesion.setAttribute(ATRIBUTO_SESION, nuevo);
        return nuevo;
    }

    private void marcarAbierta(HttpSession sesion, AdultoMayor a) {
        Map<Long, LocalDateTime> m = fichasAbiertas(sesion);
        m.put(a.getId(), ahora().plusMinutes(minutosAbierta));
        sesion.setAttribute(ATRIBUTO_SESION, m);
    }

    private boolean estaAbierta(HttpSession sesion, AdultoMayor a) {
        LocalDateTime hasta = fichasAbiertas(sesion).get(a.getId());
        return hasta != null && ahora().isBefore(hasta);
    }

    /** Evita que alguien cambie el dueño, el id o el PIN cifrado desde el formulario. */
    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.setDisallowedFields("id", "familiar", "medicamentos", "adultoMayor",
                "pinHash", "pinIntentos", "pinBloqueadoHasta");
    }

    private Usuario yo(Principal p) {
        return usuarios.findByCorreoIgnoreCase(p.getName()).orElseThrow();
    }

    private AdultoMayor miFicha(Long id, Usuario yo) {
        return adultos.findByIdAndFamiliar(id, yo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ficha no encontrada"));
    }

    /** La ficha solo se ve o se cambia si la familia escribió el PIN hace poco. */
    private boolean abierta(AdultoMayor a, HttpSession sesion) {
        return a.isTienePin() && estaAbierta(sesion, a);
    }

    private String cerrada(Long id, RedirectAttributes ra) {
        ra.addFlashAttribute("error", "Por seguridad la ficha se cerró. Escribe el PIN de nuevo.");
        return "redirect:/familiar/adultos/" + id;
    }

    // ------------------------------------------------------------------ lista y creación

    @GetMapping("/adultos")
    public String lista(Principal p, Model model) {
        model.addAttribute("adultos", adultos.findByFamiliarOrderByNombreAsc(yo(p)));
        return "familiar/adultos";
    }

    @GetMapping("/adultos/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("adulto", new AdultoMayor());
        model.addAttribute("titulo", "Nueva ficha");
        return "familiar/adulto-form";
    }

    @PostMapping("/adultos")
    public String crear(@Valid @ModelAttribute("adulto") AdultoMayor adulto, BindingResult br,
                        Principal p, HttpSession sesion, Model model, RedirectAttributes ra) {
        String errorPin = AdultoMayor.validarPin(adulto.getPin(), adulto.getPinConfirmacion());
        if (errorPin != null) br.rejectValue("pin", "pin", errorPin);
        if (br.hasErrors()) {
            adulto.setPin(null);
            adulto.setPinConfirmacion(null);
            model.addAttribute("titulo", "Nueva ficha");
            return "familiar/adulto-form";
        }
        Usuario yo = yo(p);
        adulto.setFamiliar(yo);
        asignarPin(adulto, adulto.getPin());
        adultos.save(adulto);
        marcarAbierta(sesion, adulto);
        auditoria.registrar(yo.getCorreo(), "CREAR_FICHA", "Ficha de " + adulto.getNombre());
        ra.addFlashAttribute("ok", "Ficha creada y protegida con tu PIN. Ahora agrega sus medicamentos.");
        return "redirect:/familiar/adultos/" + adulto.getId();
    }

    // ------------------------------------------------------------------ ver la ficha (con PIN)

    @GetMapping("/adultos/{id}")
    public String detalle(@PathVariable Long id, Principal p, HttpSession sesion, Model model) {
        AdultoMayor a = miFicha(id, yo(p));
        if (!a.isTienePin() || !estaAbierta(sesion, a)) {
            model.addAttribute("adulto", a);
            model.addAttribute("bloqueoMinutos", minutosBloqueada(a));
            return "familiar/ficha-pin";
        }
        model.addAttribute("adulto", a);
        model.addAttribute("minutosAbierta", minutosAbierta);
        if (!model.containsAttribute("medicamento")) model.addAttribute("medicamento", new Medicamento());
        return "familiar/adulto-detalle";
    }

    /** Fichas creadas antes del PIN: la familia crea uno la primera vez que la abre. */
    @PostMapping("/adultos/{id}/pin/crear")
    public String crearPin(@PathVariable Long id, @RequestParam String pin, @RequestParam String pinConfirmacion,
                           Principal p, HttpSession sesion, RedirectAttributes ra) {
        Usuario yo = yo(p);
        AdultoMayor a = miFicha(id, yo);
        if (a.isTienePin()) {
            ra.addFlashAttribute("error", "Esta ficha ya tiene PIN.");
            return "redirect:/familiar/adultos/" + id;
        }
        String error = AdultoMayor.validarPin(pin, pinConfirmacion);
        if (error != null) {
            ra.addFlashAttribute("error", error);
        } else {
            guardarPin(a, pin, yo, sesion, "CAMBIAR_PIN_FICHA");
            ra.addFlashAttribute("ok", "PIN creado. Desde ahora la ficha se abre con él.");
        }
        return "redirect:/familiar/adultos/" + id;
    }

    @PostMapping("/adultos/{id}/pin/abrir")
    @Transactional
    public String abrir(@PathVariable Long id, @RequestParam(required = false) String pin,
                        Principal p, HttpSession sesion, RedirectAttributes ra) {
        Usuario yo = yo(p);
        AdultoMayor a = miFicha(id, yo);
        long espera = minutosBloqueada(a);
        if (espera > 0) {
            ra.addFlashAttribute("error", "Demasiados intentos. Espera " + espera
                    + " minutos o restablece el PIN con tu contraseña.");
            return "redirect:/familiar/adultos/" + id;
        }
        if (pin != null && a.getPinHash() != null && encoder.matches(pin, a.getPinHash())) {
            a.setPinIntentos(0);
            a.setPinBloqueadoHasta(null);
            adultos.save(a);
            marcarAbierta(sesion, a);
            auditoria.registrar(yo.getCorreo(), "ABRIR_FICHA", "Ficha de " + a.getNombre());
            return "redirect:/familiar/adultos/" + id;
        }
        int intentos = a.getPinIntentos() + 1;
        auditoria.registrar(yo.getCorreo(), "PIN_INCORRECTO", "Ficha de " + a.getNombre() + " (intento " + intentos + ")");
        if (intentos >= intentosMaximos) {
            a.setPinIntentos(0);
            a.setPinBloqueadoHasta(ahora().plusMinutes(minutosBloqueo));
            ra.addFlashAttribute("error", "PIN incorrecto. La ficha quedó bloqueada " + minutosBloqueo + " minutos.");
        } else {
            a.setPinIntentos(intentos);
            int quedan = intentosMaximos - intentos;
            ra.addFlashAttribute("error", "PIN incorrecto. Te quedan " + quedan + (quedan == 1 ? " intento." : " intentos."));
        }
        adultos.save(a);
        return "redirect:/familiar/adultos/" + id;
    }

    @PostMapping("/adultos/{id}/pin/restablecer")
    public String restablecer(@PathVariable Long id, @RequestParam String contrasena,
                              @RequestParam String pin, @RequestParam String pinConfirmacion,
                              Principal p, HttpSession sesion, RedirectAttributes ra) {
        Usuario yo = yo(p);
        AdultoMayor a = miFicha(id, yo);
        String error;
        if (contrasena == null || !encoder.matches(contrasena, yo.getPassword())) {
            auditoria.registrar(yo.getCorreo(), "PIN_RESTABLECER_FALLIDO", "Ficha de " + a.getNombre());
            error = "La contraseña de tu cuenta no es correcta.";
        } else {
            error = AdultoMayor.validarPin(pin, pinConfirmacion);
            if (error == null) guardarPin(a, pin, yo, sesion, "RESTABLECER_PIN_FICHA");
        }
        if (error != null) {
            ra.addFlashAttribute("error", error);
            ra.addFlashAttribute("mostrarRestablecer", true);
        } else {
            ra.addFlashAttribute("ok", "PIN restablecido.");
        }
        return "redirect:/familiar/adultos/" + id;
    }

    @PostMapping("/adultos/{id}/pin/cambiar")
    public String cambiarPin(@PathVariable Long id, @RequestParam String pin, @RequestParam String pinConfirmacion,
                             Principal p, HttpSession sesion, RedirectAttributes ra) {
        AdultoMayor a = miFicha(id, yo(p));
        if (!abierta(a, sesion)) return cerrada(id, ra);
        String error = AdultoMayor.validarPin(pin, pinConfirmacion);
        if (error != null) {
            ra.addFlashAttribute("error", error);
        } else {
            guardarPin(a, pin, yo(p), sesion, "CAMBIAR_PIN_FICHA");
            ra.addFlashAttribute("ok", "PIN cambiado.");
        }
        return "redirect:/familiar/adultos/" + id;
    }

    @PostMapping("/adultos/{id}/cerrar")
    public String cerrar(@PathVariable Long id, Principal p, HttpSession sesion, RedirectAttributes ra) {
        AdultoMayor a = miFicha(id, yo(p));
        Map<Long, LocalDateTime> m = fichasAbiertas(sesion);
        m.remove(a.getId());
        sesion.setAttribute(ATRIBUTO_SESION, m);
        ra.addFlashAttribute("ok", "Ficha cerrada.");
        return "redirect:/familiar/adultos";
    }

    // ------------------------------------------------------------------ editar (con la ficha abierta)

    @GetMapping("/adultos/{id}/editar")
    public String editar(@PathVariable Long id, Principal p, HttpSession sesion, Model model, RedirectAttributes ra) {
        AdultoMayor a = miFicha(id, yo(p));
        if (!abierta(a, sesion)) return cerrada(id, ra);
        model.addAttribute("adulto", a);
        model.addAttribute("titulo", "Editar ficha");
        return "familiar/adulto-form";
    }

    @PostMapping("/adultos/{id}")
    public String actualizar(@PathVariable Long id, @Valid @ModelAttribute("adulto") AdultoMayor datos, BindingResult br,
                             Principal p, HttpSession sesion, Model model, RedirectAttributes ra) {
        AdultoMayor a = miFicha(id, yo(p));
        if (!abierta(a, sesion)) return cerrada(id, ra);
        if (br.hasErrors()) {
            datos.setId(id);
            model.addAttribute("titulo", "Editar ficha");
            return "familiar/adulto-form";
        }
        a.setNombre(datos.getNombre());
        a.setDocumento(datos.getDocumento());
        a.setFechaNacimiento(datos.getFechaNacimiento());
        a.setDireccion(datos.getDireccion());
        a.setCondiciones(datos.getCondiciones());
        a.setAlergias(datos.getAlergias());
        a.setContactoNombre(datos.getContactoNombre());
        a.setContactoParentesco(datos.getContactoParentesco());
        a.setContactoTelefono(datos.getContactoTelefono());
        adultos.save(a);
        auditoria.registrar(yo(p).getCorreo(), "EDITAR_FICHA", "Ficha de " + a.getNombre());
        ra.addFlashAttribute("ok", "Ficha actualizada.");
        return "redirect:/familiar/adultos/" + id;
    }

    @PostMapping("/adultos/{id}/medicamentos")
    public String agregarMedicamento(@PathVariable Long id, @Valid @ModelAttribute("medicamento") Medicamento med,
                                     BindingResult br, Principal p, HttpSession sesion, Model model, RedirectAttributes ra) {
        AdultoMayor a = miFicha(id, yo(p));
        if (!abierta(a, sesion)) return cerrada(id, ra);
        if (br.hasErrors()) {
            model.addAttribute("adulto", a);
            model.addAttribute("minutosAbierta", minutosAbierta);
            return "familiar/adulto-detalle";
        }
        med.setHoras(String.join(", ", med.getListaHoras()));
        med.setAdultoMayor(a);
        a.getMedicamentos().add(med);
        adultos.save(a);
        auditoria.registrar(yo(p).getCorreo(), "AGREGAR_MEDICAMENTO", med.getNombre() + " para " + a.getNombre());
        ra.addFlashAttribute("ok", "Medicamento agregado: " + med.getNombre());
        return "redirect:/familiar/adultos/" + id;
    }

    @PostMapping("/adultos/{id}/medicamentos/{medId}/eliminar")
    public String eliminarMedicamento(@PathVariable Long id, @PathVariable Long medId, Principal p,
                                      HttpSession sesion, RedirectAttributes ra) {
        AdultoMayor a = miFicha(id, yo(p));
        if (!abierta(a, sesion)) return cerrada(id, ra);
        boolean quitado = a.getMedicamentos().removeIf(m -> m.getId().equals(medId));
        if (quitado) {
            adultos.save(a);
            auditoria.registrar(yo(p).getCorreo(), "ELIMINAR_MEDICAMENTO", "Medicamento " + medId + " de " + a.getNombre());
            ra.addFlashAttribute("ok", "Medicamento eliminado.");
        }
        return "redirect:/familiar/adultos/" + id;
    }
}
