package com.molinero.bodega.catalogo.infrastructure.persistence;

import com.molinero.bodega.catalogo.domain.TipoEtiqueta;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoEtiquetaRepository extends JpaRepository<TipoEtiqueta, Long> {
}
