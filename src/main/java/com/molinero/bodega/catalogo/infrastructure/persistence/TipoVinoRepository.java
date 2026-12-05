package com.molinero.bodega.catalogo.infrastructure.persistence;

import com.molinero.bodega.catalogo.domain.TipoVino;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoVinoRepository extends JpaRepository<TipoVino, Long> {
}
