package com.molinero.bodega.venta.infrastructure.persistence;

import com.molinero.bodega.venta.domain.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface VentaRepository extends JpaRepository<Venta, Long>, JpaSpecificationExecutor<Venta> {

    long countByBotellaId(Long botellaId);
}
