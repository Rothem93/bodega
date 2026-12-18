package com.molinero.bodega.operacion.infrastructure.persistence;

import com.molinero.bodega.operacion.domain.OperacionBodega;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OperacionBodegaRepository extends JpaRepository<OperacionBodega, Long> {

    @Query(value = """
            SELECT o FROM OperacionBodega o
            WHERE o.barricaOrigenId = :barricaId
               OR EXISTS (SELECT 1 FROM OperacionBodega x JOIN x.destinos d WHERE x = o AND d.barricaId = :barricaId)
               OR EXISTS (SELECT 1 FROM OperacionBodega y JOIN y.origenes g WHERE y = o AND g.barricaId = :barricaId)
            """)
    Page<OperacionBodega> findByBarrica(@Param("barricaId") Long barricaId, Pageable pageable);

    List<OperacionBodega> findByVinoIdOrderByFechaDesc(Long vinoId);

    long countByProductoEnologicoId(Long productoEnologicoId);
}
