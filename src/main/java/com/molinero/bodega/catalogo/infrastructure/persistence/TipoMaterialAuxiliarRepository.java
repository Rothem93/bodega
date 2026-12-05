package com.molinero.bodega.catalogo.infrastructure.persistence;

import com.molinero.bodega.catalogo.domain.TipoMaterialAuxiliar;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoMaterialAuxiliarRepository extends JpaRepository<TipoMaterialAuxiliar, Long> {
}
