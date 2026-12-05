package com.molinero.bodega.catalogo.infrastructure.persistence;

import com.molinero.bodega.catalogo.domain.TipoCanula;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoCanulaRepository extends JpaRepository<TipoCanula, Long> {
}
