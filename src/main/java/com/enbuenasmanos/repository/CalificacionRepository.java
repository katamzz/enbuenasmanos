package com.enbuenasmanos.repository;

import com.enbuenasmanos.model.Calificacion;
import com.enbuenasmanos.model.CuidadorPerfil;
import com.enbuenasmanos.model.Turno;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CalificacionRepository extends JpaRepository<Calificacion, Long> {

    boolean existsByTurno(Turno turno);

    Optional<Calificacion> findByTurno(Turno turno);

    /** RN-08: últimas calificaciones del cuidador (las cinco más recientes deciden la revisión). */
    List<Calificacion> findTop5ByCuidadorOrderByCreadaEnDesc(CuidadorPerfil cuidador);

    @EntityGraph(attributePaths = {"turno", "turno.adultoMayor", "familiar"})
    List<Calificacion> findByCuidadorOrderByCreadaEnDesc(CuidadorPerfil cuidador);

    List<Calificacion> findByCuidador(CuidadorPerfil cuidador);

    List<Calificacion> findByCreadaEnBetween(LocalDateTime desde, LocalDateTime hasta);
}
