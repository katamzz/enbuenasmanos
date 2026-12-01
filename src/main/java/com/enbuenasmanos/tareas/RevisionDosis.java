package com.enbuenasmanos.tareas;

import com.enbuenasmanos.config.ReglasNegocio;
import com.enbuenasmanos.model.*;
import com.enbuenasmanos.repository.AlertaRepository;
import com.enbuenasmanos.repository.EntradaBitacoraRepository;
import com.enbuenasmanos.repository.MovimientoRepository;
import com.enbuenasmanos.repository.TurnoRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Sprint 3 · HU-14 / RN-05. Tarea programada (no es una capa de servicio):
 * cada minuto revisa los turnos EN_CURSO y, si a los 30 minutos de la hora de una dosis
 * no hay una entrada que la registre, crea una alerta para la familia y el Coordinador.
 * Una dosis cuenta como registrada si se anotó desde una hora antes de la hora programada.
 */
@Component
public class RevisionDosis {

    private final TurnoRepository turnos;
    private final EntradaBitacoraRepository bitacora;
    private final AlertaRepository alertas;
    private final MovimientoRepository movimientos;
    private final ReglasNegocio reglas;
    private final Clock reloj;

    public RevisionDosis(TurnoRepository turnos, EntradaBitacoraRepository bitacora, AlertaRepository alertas,
                         MovimientoRepository movimientos, ReglasNegocio reglas, Clock reloj) {
        this.turnos = turnos;
        this.bitacora = bitacora;
        this.alertas = alertas;
        this.movimientos = movimientos;
        this.reglas = reglas;
        this.reloj = reloj;
    }

    @Scheduled(fixedDelayString = "${ebm.alertas.revision-ms:60000}", initialDelay = 15000)
    @Transactional
    public int revisar() {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        LocalDateTime limite = ahora.minusMinutes(reglas.alertaMedicamentoMinutos());
        int nuevas = 0;
        for (Turno t : turnos.findByEstado(EstadoTurno.EN_CURSO)) {
            LocalDateTime hasta = t.getFin().isBefore(limite) ? t.getFin() : limite;
            for (Medicamento m : t.getAdultoMayor().getMedicamentos()) {
                for (LocalDateTime toma : m.tomasEntre(t.getInicio(), hasta)) {
                    boolean registrada = bitacora.existsByTurnoAndMedicamentoIdAndRegistradaEnGreaterThanEqual(
                            t, m.getId(), toma.minusHours(1));
                    if (registrada || alertas.existsByTurnoAndMedicamentoIdAndHoraProgramada(t, m.getId(), toma)) continue;
                    alertas.save(Alerta.dosisOmitida(t, m, toma, ahora));
                    movimientos.registrar("sistema", "ALERTA_DOSIS",
                            "Turno " + t.getId() + " · " + m.getNombre() + " de las " + toma.toLocalTime());
                    nuevas++;
                }
            }
        }
        return nuevas;
    }
}
