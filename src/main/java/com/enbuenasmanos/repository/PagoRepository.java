package com.enbuenasmanos.repository;

import com.enbuenasmanos.model.EstadoPago;
import com.enbuenasmanos.model.Pago;
import com.enbuenasmanos.model.Turno;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    Optional<Pago> findByTurno(Turno turno);

    @EntityGraph(attributePaths = {"turno", "turno.adultoMayor", "turno.solicitadoPor", "turno.cuidador", "turno.cuidador.usuario"})
    List<Pago> findByEstadoOrderByReportadoEnAsc(EstadoPago estado);

    @EntityGraph(attributePaths = {"turno", "turno.adultoMayor", "turno.solicitadoPor"})
    List<Pago> findTop30ByEstadoOrderByVerificadoEnDesc(EstadoPago estado);

    List<Pago> findByEstadoAndVerificadoEnBetween(EstadoPago estado, LocalDateTime desde, LocalDateTime hasta);

    long countByEstado(EstadoPago estado);
}
