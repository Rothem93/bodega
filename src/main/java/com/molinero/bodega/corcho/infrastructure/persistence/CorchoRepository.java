package com.molinero.bodega.corcho.infrastructure.persistence;

import com.molinero.bodega.corcho.domain.Corcho;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface CorchoRepository extends JpaRepository<Corcho, Long> {
    @Query("SELECT c FROM Corcho c WHERE c.umbralWarning IS NOT NULL AND c.cantidad <= c.umbralWarning")
    List<Corcho> findBajoUmbral();
    Optional<Corcho> findByCodigoBarras(String codigoBarras);

    long countByTipoCorchoId(Long tipoId);
}
