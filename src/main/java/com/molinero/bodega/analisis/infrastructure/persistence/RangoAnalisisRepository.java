package com.molinero.bodega.analisis.infrastructure.persistence;

import com.molinero.bodega.analisis.domain.RangoAnalisis;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RangoAnalisisRepository extends JpaRepository<RangoAnalisis, Long> {

    long countByTipoVinoId(Long tipoVinoId);
}
