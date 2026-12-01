package com.enbuenasmanos.repository;

import com.enbuenasmanos.model.Documento;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentoRepository extends JpaRepository<Documento, Long> {
}
