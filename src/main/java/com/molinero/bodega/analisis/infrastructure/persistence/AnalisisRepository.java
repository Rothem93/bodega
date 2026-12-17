package com.molinero.bodega.analisis.infrastructure.persistence;

import com.molinero.bodega.analisis.domain.Analisis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AnalisisRepository extends JpaRepository<Analisis, Long>, JpaSpecificationExecutor<Analisis> {

    /** El último análisis de cada recipiente: el de fecha más reciente y, el mismo día, el último registrado. */
    @Query("""
            SELECT a FROM Analisis a
            WHERE NOT EXISTS (SELECT 1 FROM Analisis b WHERE b.barricaId = a.barricaId
                              AND (b.fecha > a.fecha OR (b.fecha = a.fecha AND b.id > a.id)))
            """)
    List<Analisis> findUltimoDeCadaBarrica();
}
