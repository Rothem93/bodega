package com.molinero.bodega.etiqueta.infrastructure.persistence;

import com.molinero.bodega.etiqueta.domain.Etiqueta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface EtiquetaRepository extends JpaRepository<Etiqueta, Long> {
    @Query("SELECT e FROM Etiqueta e WHERE e.umbralWarning IS NOT NULL AND e.cantidad <= e.umbralWarning")
    List<Etiqueta> findBajoUmbral();
    Optional<Etiqueta> findByCodigoBarras(String codigoBarras);

    long countByTipoEtiquetaId(Long tipoId);
}
