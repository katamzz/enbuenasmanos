package com.enbuenasmanos.repository;

import com.enbuenasmanos.model.Tarifa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.util.List;

public interface TarifaRepository extends JpaRepository<Tarifa, Integer> {

    List<Tarifa> findAllByOrderByDuracionHorasAsc();

    /** Valor vigente para un turno de esas horas (null si el Administrador no la ha definido). */
    default BigDecimal valorPara(int horas) {
        return findById(horas).map(Tarifa::getValor).orElse(null);
    }
}
