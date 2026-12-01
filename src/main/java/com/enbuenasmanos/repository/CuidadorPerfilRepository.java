package com.enbuenasmanos.repository;

import com.enbuenasmanos.model.CuidadorPerfil;
import com.enbuenasmanos.model.EstadoCuidador;
import com.enbuenasmanos.model.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CuidadorPerfilRepository extends JpaRepository<CuidadorPerfil, Long> {
    Optional<CuidadorPerfil> findByUsuario(Usuario usuario);
    List<CuidadorPerfil> findByEstadoOrderByUsuarioNombreAsc(EstadoCuidador estado);

    /** Hoja de vida pública: solo de cuidadores verificados. */
    Optional<CuidadorPerfil> findByIdAndEstado(Long id, EstadoCuidador estado);
    List<CuidadorPerfil> findAllByOrderByUsuarioNombreAsc();
    long countByEstado(EstadoCuidador estado);

    /** RN-08: cuidadores con promedio bajo que el Coordinador debe revisar. */
    List<CuidadorPerfil> findByRequiereRevisionTrueOrderByUsuarioNombreAsc();

    long countByRequiereRevisionTrue();

    /**
     * ADR-003: bloquea la fila del cuidador mientras se asigna un turno, para que
     * dos coordinadores no le asignen al mismo tiempo dos turnos que se crucen.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CuidadorPerfil c where c.id = :id")
    Optional<CuidadorPerfil> bloquear(@Param("id") Long id);
}
