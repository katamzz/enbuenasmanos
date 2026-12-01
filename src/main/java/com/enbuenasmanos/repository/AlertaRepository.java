package com.enbuenasmanos.repository;

import com.enbuenasmanos.model.Alerta;
import com.enbuenasmanos.model.TipoAlerta;
import com.enbuenasmanos.model.Turno;
import com.enbuenasmanos.model.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {

    /** RN-05: evita repetir la alerta de la misma dosis. */
    boolean existsByTurnoAndMedicamentoIdAndHoraProgramada(Turno turno, Long medicamentoId, LocalDateTime horaProgramada);

    @EntityGraph(attributePaths = {"turno", "turno.adultoMayor", "turno.cuidador", "turno.cuidador.usuario"})
    List<Alerta> findByAtendidaEnIsNullOrderByCreadaEnDesc();

    @EntityGraph(attributePaths = {"turno", "turno.adultoMayor", "turno.cuidador", "turno.cuidador.usuario"})
    List<Alerta> findTop30ByAtendidaEnIsNotNullOrderByAtendidaEnDesc();

    @EntityGraph(attributePaths = {"medicamento"})
    List<Alerta> findByTurnoOrderByCreadaEnDesc(Turno turno);

    long countByAtendidaEnIsNull();

    List<Alerta> findByCreadaEnBetween(LocalDateTime desde, LocalDateTime hasta);

    long countByTipo(TipoAlerta tipo);

    /** Alertas de los adultos mayores de un familiar (RN-10: solo las suyas). */
    @EntityGraph(attributePaths = {"turno", "turno.adultoMayor", "turno.cuidador", "turno.cuidador.usuario"})
    @Query("select a from Alerta a where a.turno.adultoMayor.familiar = :familiar order by a.creadaEn desc")
    List<Alerta> delFamiliar(@Param("familiar") Usuario familiar);

    @Query("select count(a) from Alerta a where a.turno.adultoMayor.familiar = :familiar and a.atendidaEn is null")
    long pendientesDelFamiliar(@Param("familiar") Usuario familiar);
}
