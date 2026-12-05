package com.molinero.bodega.catalogo.infrastructure.persistence;

import com.molinero.bodega.catalogo.domain.TipoCorcho;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoCorchoRepository extends JpaRepository<TipoCorcho, Long> {
}
