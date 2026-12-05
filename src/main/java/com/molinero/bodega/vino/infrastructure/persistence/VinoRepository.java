package com.molinero.bodega.vino.infrastructure.persistence;

import com.molinero.bodega.vino.domain.Vino;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface VinoRepository extends JpaRepository<Vino, Long> {
    Optional<Vino> findByCodigoBarras(String codigoBarras);

    long countByTipoUvaId(Long tipoId);

    long countByTipoVinoId(Long tipoId);

    long countByLoteId(Long loteId);
}
