package com.enbuenasmanos.repository;

import com.enbuenasmanos.model.EntradaBitacora;
import com.enbuenasmanos.model.Turno;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;

/**
 * RN-06: solo permite agregar y leer. A propósito no extiende JpaRepository,
 * así que no existen métodos para editar ni borrar entradas.
 */
public interface EntradaBitacoraRepository extends Repository<EntradaBitacora, Long> {

    EntradaBitacora save(EntradaBitacora entrada);

    Optional<EntradaBitacora> findByIdAndTurno(Long id, Turno turno);

    @EntityGraph(attributePaths = {"autor", "corrigeA"})
    List<EntradaBitacora> findByTurnoOrderByIdAsc(Turno turno);

    long countByTurno(Turno turno);

    /** RN-05: ¿se registró ese medicamento desde cierta hora? */
    boolean existsByTurnoAndMedicamentoIdAndRegistradaEnGreaterThanEqual(Turno turno, Long medicamentoId, java.time.LocalDateTime desde);
}
