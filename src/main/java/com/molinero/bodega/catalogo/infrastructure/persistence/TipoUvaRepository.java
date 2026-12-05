package com.molinero.bodega.catalogo.infrastructure.persistence;

import com.molinero.bodega.catalogo.domain.TipoUva;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoUvaRepository extends JpaRepository<TipoUva, Long> {
}
