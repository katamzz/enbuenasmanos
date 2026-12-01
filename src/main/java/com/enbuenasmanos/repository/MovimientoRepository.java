package com.enbuenasmanos.repository;

import com.enbuenasmanos.model.Movimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MovimientoRepository extends JpaRepository<Movimiento, Long> {
    List<Movimiento> findTop50ByOrderByFechaDesc();

    /** Registro de auditoría: quién hizo qué. */
    default void registrar(String actor, String accion, String detalle) {
        save(new Movimiento(actor, accion, detalle != null && detalle.length() > 300 ? detalle.substring(0, 300) : detalle));
    }

    long countByAccion(String accion);
}
