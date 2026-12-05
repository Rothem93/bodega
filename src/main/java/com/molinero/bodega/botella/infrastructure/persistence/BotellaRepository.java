package com.molinero.bodega.botella.infrastructure.persistence;

import com.molinero.bodega.botella.domain.Botella;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BotellaRepository extends JpaRepository<Botella, Long> {

    Optional<Botella> findByCodigoBarras(String codigoBarras);
}
