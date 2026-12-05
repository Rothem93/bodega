package com.molinero.bodega.tarea.infrastructure.persistence;

import com.molinero.bodega.tarea.EstadoTarea;
import com.molinero.bodega.tarea.domain.TareaProgramada;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface TareaProgramadaRepository extends JpaRepository<TareaProgramada, Long>,
        JpaSpecificationExecutor<TareaProgramada> {

    @Query("SELECT t FROM TareaProgramada t WHERE t.estado = 'PENDIENTE' AND t.fechaProgramada <= :ahora ORDER BY t.fechaProgramada ASC")
    List<TareaProgramada> findPendientesParaEjecutar(LocalDateTime ahora);

    List<TareaProgramada> findByEstado(EstadoTarea estado);

    /**
     * Cambia el estado solo si la tarea sigue en {@code actual}. Devuelve las filas modificadas (0 o 1),
     * así dos ejecuciones simultáneas de la misma tarea no pueden pasar ambas de PENDIENTE a EN_PROCESO.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE TareaProgramada t SET t.estado = :nuevo WHERE t.id = :id AND t.estado = :actual")
    int cambiarEstado(@Param("id") Long id, @Param("actual") EstadoTarea actual, @Param("nuevo") EstadoTarea nuevo);
}
