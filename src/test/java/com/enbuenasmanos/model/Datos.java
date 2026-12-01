package com.enbuenasmanos.model;

import java.time.LocalDateTime;

/** Objetos de prueba compartidos. "Ahora" fijo: lunes 23 de noviembre de 2026, 10:00. */
final class Datos {

    static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 23, 10, 0);

    private Datos() { }

    static Usuario usuario(long id, String correo, Rol rol) {
        Usuario u = Usuario.nuevo("Prueba " + id, correo, "3000000000", "x", rol, AHORA);
        u.setId(id);
        return u;
    }

    static CuidadorPerfil cuidador(long id, EstadoCuidador estado) {
        CuidadorPerfil c = new CuidadorPerfil();
        c.setId(id);
        c.setUsuario(usuario(100 + id, "cuidador" + id + "@prueba.co", Rol.CUIDADOR));
        c.setEstado(estado);
        return c;
    }

    static AdultoMayor rosa(Usuario familiar) {
        AdultoMayor a = new AdultoMayor();
        a.setNombre("Rosa");
        a.setFamiliar(familiar);
        a.setContactoNombre("Marta Gómez");
        a.setContactoParentesco("Hija");
        a.setContactoTelefono("3003334455");
        Medicamento m = new Medicamento();
        m.setId(7L);
        m.setNombre("Losartán");
        m.setDosis("50 mg");
        m.setHoras("08:00, 20:00");
        m.setAdultoMayor(a);
        a.getMedicamentos().add(m);
        return a;
    }

    static Turno turno(AdultoMayor a, LocalDateTime inicio, int horas, EstadoTurno estado, CuidadorPerfil c) {
        Turno t = new Turno();
        t.setId(50L);
        t.setAdultoMayor(a);
        t.setSolicitadoPor(a.getFamiliar());
        t.setInicio(inicio);
        t.setFin(inicio.plusHours(horas));
        t.setDuracionHoras(horas);
        t.setEstado(estado);
        t.setCuidador(c);
        return t;
    }
}
