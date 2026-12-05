package com.molinero.bodega.movimiento.infrastructure.persistence;

import com.molinero.bodega.movimiento.domain.MovimientoStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long>,
        JpaSpecificationExecutor<MovimientoStock> {
}
