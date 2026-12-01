package com.enbuenasmanos.model;

import com.enbuenasmanos.excepcion.ReglaNegocioException;
import org.junit.jupiter.api.Test;

import static com.enbuenasmanos.model.Datos.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Reglas del turno (RN-01, RN-03, RN-04, RN-09) probadas sobre la entidad, sin base de datos. */
class TurnoTest {

    private final Usuario familiar = usuario(1L, "familiar@prueba.co", Rol.FAMILIAR);
    private final AdultoMayor rosa = rosa(familiar);

    @Test
    void soloAceptaTurnosDe4_8o12Horas() {
        assertThatThrownBy(() -> Turno.solicitar(rosa, familiar, AHORA.plusDays(1), 6, null, AHORA, 2))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("4, 8 o 12");
    }

    @Test
    void exigeAnticipacionMinima() {
        assertThatThrownBy(() -> Turno.solicitar(rosa, familiar, AHORA.plusHours(1), 8, null, AHORA, 2))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("anticipación");
    }

    @Test
    void solicitarCalculaElFinYQuedaSolicitado() {
        Turno t = Turno.solicitar(rosa, familiar, AHORA.plusDays(1), 12, "  ", AHORA, 2);
        assertThat(t.getFin()).isEqualTo(AHORA.plusDays(1).plusHours(12));
        assertThat(t.getEstado()).isEqualTo(EstadoTurno.SOLICITADO);
        assertThat(t.getIndicaciones()).isNull();
    }

    @Test
    void soloSeAsignanCuidadoresVerificados() {
        Turno t = turno(rosa, AHORA.plusDays(1), 8, EstadoTurno.SOLICITADO, null);
        assertThatThrownBy(() -> t.asignar(cuidador(5L, EstadoCuidador.PENDIENTE), "coord", AHORA))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("RN-01");
        t.asignar(cuidador(5L, EstadoCuidador.VERIFICADO), "coord", AHORA);
        assertThat(t.getEstado()).isEqualTo(EstadoTurno.ASIGNADO);
    }

    @Test
    void cancelarConMenosDe24HorasTieneCosto() {
        Turno t = turno(rosa, AHORA.plusHours(10), 8, EstadoTurno.ASIGNADO, cuidador(5L, EstadoCuidador.VERIFICADO));
        t.cancelar(AHORA, 24, null);
        assertThat(t.getEstado()).isEqualTo(EstadoTurno.CANCELADO);
        assertThat(t.isCancelacionConCosto()).isTrue();
    }

    @Test
    void cancelarConTiempoNoTieneCosto() {
        Turno t = turno(rosa, AHORA.plusDays(3), 8, EstadoTurno.SOLICITADO, null);
        t.cancelar(AHORA, 24, "Viaje");
        assertThat(t.isCancelacionConCosto()).isFalse();
        assertThat(t.getMotivoCancelacion()).isEqualTo("Viaje");
    }

    @Test
    void flujoConfirmarLlegarYSalir() {
        CuidadorPerfil c = cuidador(5L, EstadoCuidador.VERIFICADO);
        Turno t = turno(rosa, AHORA.plusMinutes(20), 4, EstadoTurno.ASIGNADO, c);
        t.confirmar(AHORA);
        assertThat(t.puedeLlegar(AHORA, 30)).isTrue();
        assertThat(t.puedeLlegar(AHORA.minusMinutes(20), 30)).isFalse();
        t.registrarLlegada(AHORA, 30);
        assertThat(t.getEstado()).isEqualTo(EstadoTurno.EN_CURSO);
        t.registrarSalida(AHORA.plusHours(4));
        assertThat(t.getEstado()).isEqualTo(EstadoTurno.FINALIZADO);
    }

    @Test
    void laBitacoraSoloSeAbreConElTurnoEnCurso() {
        CuidadorPerfil c = cuidador(5L, EstadoCuidador.VERIFICADO);
        Turno t = turno(rosa, AHORA.plusHours(1), 4, EstadoTurno.CONFIRMADO, c);
        assertThatThrownBy(() -> t.exigirBitacoraAbierta(c.getUsuario()))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("RN-04");
        Usuario otro = usuario(99L, "otro@prueba.co", Rol.CUIDADOR);
        t.setEstado(EstadoTurno.EN_CURSO);
        assertThatThrownBy(() -> t.exigirBitacoraAbierta(otro))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("cuidador asignado");
    }
}
