package com.enbuenasmanos.repository;

import com.enbuenasmanos.model.AdultoMayor;
import com.enbuenasmanos.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AdultoMayorRepository extends JpaRepository<AdultoMayor, Long> {
    List<AdultoMayor> findByFamiliarOrderByNombreAsc(Usuario familiar);
    /** Busca la ficha solo si pertenece a ese familiar (RN-10). */
    Optional<AdultoMayor> findByIdAndFamiliar(Long id, Usuario familiar);
}
