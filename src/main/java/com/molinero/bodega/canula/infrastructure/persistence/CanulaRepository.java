package com.molinero.bodega.canula.infrastructure.persistence;

import com.molinero.bodega.canula.domain.Canula;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface CanulaRepository extends JpaRepository<Canula, Long> {
    @Query("SELECT c FROM Canula c WHERE c.umbralWarning IS NOT NULL AND c.cantidad <= c.umbralWarning")
    List<Canula> findBajoUmbral();
    Optional<Canula> findByCodigoBarras(String codigoBarras);

    long countByTipoCanulaId(Long tipoId);
}
