package com.molinero.bodega.vino.infrastructure.persistence;

import com.molinero.bodega.vino.domain.Vino;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface VinoRepository extends JpaRepository<Vino, Long> {
    Optional<Vino> findByCodigoBarras(String codigoBarras);

    long countByTipoUvaId(Long tipoId);

    long countByTipoVinoId(Long tipoId);

    long countByLoteId(Long loteId);

    /** Vinos de coupage que llevan el vino {@code vinoId} en su composición. */
    @Query("SELECT count(DISTINCT v) FROM Vino v JOIN v.composicion c WHERE KEY(c) = :vinoId")
    long countConComponente(@Param("vinoId") Long vinoId);
}
