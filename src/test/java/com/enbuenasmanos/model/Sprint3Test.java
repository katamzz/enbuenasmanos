package com.enbuenasmanos.model;

import com.enbuenasmanos.excepcion.ReglaNegocioException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.enbuenasmanos.model.Datos.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Reglas del Sprint 3: RN-05 alertas de dosis, RN-07 novedad urgente, RN-08 calificaciones, RN-09 pagos. */
class Sprint3Test {

    private final Usuario familiar = usuario(1L, "familiar@prueba.co", Rol.FAMILIAR);
    private final AdultoMayor rosa = rosa(familiar);
    private final CuidadorPerfil sandra = cuidador(5L, EstadoCuidador.VERIFICADO);

    // ---------- RN-05 ----------
    @Test
    void tomasEntreDevuelveLasHorasProgramadasDelTurno() {
        Medicamento m = rosa.getMedicamentos().get(0);
        assertThat(m.tomasEntre(AHORA.withHour(6), AHORA.withHour(22)))
                .containsExactly(AHORA.withHour(8), AHORA.withHour(20));
        assertThat(m.tomasEntre(AHORA.withHour(9), AHORA.withHour(12))).isEmpty();
    }

    @Test
    void laAlertaDeDosisLlevaElContactoDeEmergencia() {
        Turno t = turno(rosa, AHORA.withHour(6), 8, EstadoTurno.EN_CURSO, sandra);
        Alerta a = Alerta.dosisOmitida(t, rosa.getMedicamentos().get(0), AHORA.withHour(8), AHORA.withHour(8).plusMinutes(31));
        assertThat(a.getTipo()).isEqualTo(TipoAlerta.MEDICAMENTO_OMITIDO);
        assertThat(a.getMensaje()).contains("Losartán").contains("08:00");
        assertThat(a.getContactoEmergencia()).contains("Marta Gómez").contains("3003334455");
        assertThat(a.isPendiente()).isTrue();
        a.atender("coord", "Llamé a la cuidadora", AHORA.withHour(8).plusMinutes(45));
        assertThat(a.isPendiente()).isFalse();
        assertThat(a.getMinutosAtencion()).isEqualTo(14);
    }

    // ---------- RN-07 ----------
    @Test
    void soloUnaNovedadPuedeSerUrgente() {
        Turno t = turno(rosa, AHORA.minusHours(1), 8, EstadoTurno.EN_CURSO, sandra);
        assertThatThrownBy(() -> EntradaBitacora.nueva(t, sandra.getUsuario(), TipoEntrada.COMIDA, null, "Almorzó", null, true, AHORA))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("urgente");
        EntradaBitacora e = EntradaBitacora.nueva(t, sandra.getUsuario(), TipoEntrada.NOVEDAD, null, "Se cayó", null, true, AHORA);
        assertThat(e.isUrgente()).isTrue();
        assertThat(Alerta.novedadUrgente(t, e, AHORA).getMensaje()).contains("Se cayó");
    }

    @Test
    void unMedicamentoDebeSerDeLaListaProgramada() {
        Turno t = turno(rosa, AHORA.minusHours(1), 8, EstadoTurno.EN_CURSO, sandra);
        assertThatThrownBy(() -> EntradaBitacora.nueva(t, sandra.getUsuario(), TipoEntrada.MEDICAMENTO, 999L, null, null, false, AHORA))
                .isInstanceOf(ReglaNegocioException.class);
        EntradaBitacora e = EntradaBitacora.nueva(t, sandra.getUsuario(), TipoEntrada.MEDICAMENTO, 7L, null, null, false, AHORA);
        assertThat(e.getDescripcion()).startsWith("Administrado: Losartán");
    }

    // ---------- RN-08 ----------
    @Test
    void soloSeCalificaUnTurnoFinalizadoDe1a5() {
        Turno enCurso = turno(rosa, AHORA.minusHours(1), 8, EstadoTurno.EN_CURSO, sandra);
        assertThatThrownBy(() -> Calificacion.de(enCurso, familiar, 5, null, AHORA))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("finalizado");
        Turno fin = turno(rosa, AHORA.minusHours(9), 8, EstadoTurno.FINALIZADO, sandra);
        assertThatThrownBy(() -> Calificacion.de(fin, familiar, 6, null, AHORA)).isInstanceOf(ReglaNegocioException.class);
        assertThat(Calificacion.de(fin, familiar, 4, null, AHORA).getPuntaje()).isEqualTo(4);
    }

    @Test
    void unaCalificacionBajaExigeComentario() {
        Turno fin = turno(rosa, AHORA.minusHours(9), 8, EstadoTurno.FINALIZADO, sandra);
        assertThatThrownBy(() -> Calificacion.de(fin, familiar, 2, " ", AHORA))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("qué pasó");
    }

    // ---------- RN-09 ----------
    @Test
    void cancelacionConCostoCobraElPorcentaje() {
        Turno t = turno(rosa, AHORA.plusHours(5), 4, EstadoTurno.CANCELADO, null);
        t.setCancelacionConCosto(true);
        t.setValor(new BigDecimal("80000"));
        assertThat(Pago.valorACobrar(t, 50)).isEqualByComparingTo("40000");
    }

    @Test
    void nequiExigeReferenciaYLuegoVerificacion() {
        Turno t = turno(rosa, AHORA.minusHours(9), 8, EstadoTurno.FINALIZADO, sandra);
        t.setValor(new BigDecimal("140000"));
        Pago p = new Pago();
        assertThatThrownBy(() -> p.reportarNequi(t, "12", t.getValor(), AHORA))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("referencia");
        p.reportarNequi(t, "m7k2p9q4", t.getValor(), AHORA);
        assertThat(p.getEstado()).isEqualTo(EstadoPago.REPORTADO);
        assertThat(p.getReferencia()).isEqualTo("M7K2P9Q4");
        assertThatThrownBy(() -> p.verificar(false, "coord", "", AHORA)).isInstanceOf(ReglaNegocioException.class);
        p.verificar(true, "coord", null, AHORA);
        assertThat(p.getEstado()).isEqualTo(EstadoPago.VERIFICADO);
        assertThatThrownBy(() -> p.registrarEfectivo(t, t.getValor(), "coord", AHORA))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("pagado");
    }
}
