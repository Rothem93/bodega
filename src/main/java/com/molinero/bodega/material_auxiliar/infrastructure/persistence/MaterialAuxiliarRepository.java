package com.molinero.bodega.material_auxiliar.infrastructure.persistence;

import com.molinero.bodega.material_auxiliar.domain.MaterialAuxiliar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MaterialAuxiliarRepository extends JpaRepository<MaterialAuxiliar, Long> {

    @Query("SELECT m FROM MaterialAuxiliar m WHERE m.umbralWarning IS NOT NULL AND m.cantidad <= m.umbralWarning")
    List<MaterialAuxiliar> findBajoUmbral();

    Optional<MaterialAuxiliar> findByCodigoBarras(String codigoBarras);

    long countByTipoMaterialAuxiliarId(Long tipoId);
}
