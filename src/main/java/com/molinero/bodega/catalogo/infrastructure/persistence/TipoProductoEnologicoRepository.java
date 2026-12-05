package com.molinero.bodega.catalogo.infrastructure.persistence;

import com.molinero.bodega.catalogo.domain.TipoProductoEnologico;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoProductoEnologicoRepository extends JpaRepository<TipoProductoEnologico, Long> {
}
