package com.enbuenasmanos.repository;

import com.enbuenasmanos.model.CuidadorPerfil;
import com.enbuenasmanos.model.EstadoTurno;
import com.enbuenasmanos.model.Turno;
import com.enbuenasmanos.model.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TurnoRepository extends JpaRepository<Turno, Long> {

    /** Turnos de los adultos mayores de un familiar (RN-10). */
    @EntityGraph(attributePaths = {"adultoMayor", "cuidador", "cuidador.usuario"})
    @Query("select t from Turno t where t.adultoMayor.familiar = :familiar order by t.inicio desc")
    List<Turno> delFamiliar(@Param("familiar") Usuario familiar);

    @EntityGraph(attributePaths = {"adultoMayor", "cuidador", "cuidador.usuario"})
    @Query("select t from Turno t where t.id = :id and t.adultoMayor.familiar = :familiar")
    Optional<Turno> delFamiliar(@Param("id") Long id, @Param("familiar") Usuario familiar);

    @EntityGraph(attributePaths = {"adultoMayor", "adultoMayor.medicamentos"})
    @Query("select t from Turno t where t.cuidador = :cuidador order by t.inicio asc")
    List<Turno> delCuidador(@Param("cuidador") CuidadorPerfil cuidador);

    @EntityGraph(attributePaths = {"adultoMayor", "adultoMayor.medicamentos"})
    @Query("select t from Turno t where t.id = :id and t.cuidador = :cuidador")
    Optional<Turno> delCuidador(@Param("id") Long id, @Param("cuidador") CuidadorPerfil cuidador);

    @EntityGraph(attributePaths = {"adultoMayor", "solicitadoPor", "cuidador", "cuidador.usuario"})
    List<Turno> findByEstadoInOrderByInicioAsc(Collection<EstadoTurno> estados);

    @EntityGraph(attributePaths = {"adultoMayor", "solicitadoPor", "cuidador", "cuidador.usuario"})
    @Query("select t from Turno t where t.id = :id")
    Optional<Turno> conDetalle(@Param("id") Long id);

    long countByEstado(EstadoTurno estado);

    /** Turnos que el cuidador ya terminó; se muestran en su hoja de vida. */
    long countByCuidadorAndEstado(CuidadorPerfil cuidador, EstadoTurno estado);

    /**
     * RN-02: turnos del cuidador que chocan con [desde, hasta).
     * Quien llama amplía el rango con las horas de descanso a cada lado.
     */
    @Query("""
            select t from Turno t
            where t.cuidador = :cuidador
              and t.estado in :estados
              and t.inicio < :hasta
              and t.fin > :desde
              and t.id <> :excluir
            """)
    List<Turno> queChocan(@Param("cuidador") CuidadorPerfil cuidador,
                          @Param("estados") Collection<EstadoTurno> estados,
                          @Param("desde") LocalDateTime desde,
                          @Param("hasta") LocalDateTime hasta,
                          @Param("excluir") Long excluir);

    /** RN-02: turnos del cuidador que se cruzan con t o no le dejan el descanso mínimo. */
    default List<Turno> choques(CuidadorPerfil c, Turno t, int descansoHoras) {
        return queChocan(c, EstadoTurno.OCUPAN_AGENDA,
                t.getInicio().minusHours(descansoHoras), t.getFin().plusHours(descansoHoras), t.getId() == null ? -1L : t.getId());
    }

    // ---------- Sprint 3 ----------
    @EntityGraph(attributePaths = {"adultoMayor", "adultoMayor.medicamentos", "adultoMayor.familiar", "cuidador", "cuidador.usuario"})
    List<Turno> findByEstado(EstadoTurno estado);

    @EntityGraph(attributePaths = {"adultoMayor", "cuidador", "cuidador.usuario", "solicitadoPor"})
    List<Turno> findByInicioBetweenOrderByInicioAsc(LocalDateTime desde, LocalDateTime hasta);
}
