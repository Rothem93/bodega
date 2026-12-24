package com.molinero.bodega.tarea.infrastructure.persistence;

import com.molinero.bodega.tarea.EstadoTarea;
import com.molinero.bodega.tarea.domain.TareaProgramada;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TareaProgramadaRepository extends JpaRepository<TareaProgramada, Long>,
        JpaSpecificationExecutor<TareaProgramada> {

    /** Las de químicos/controles no: se completan al registrar su análisis (o a mano). */
    @Query("SELECT t FROM TareaProgramada t WHERE t.estado = 'PENDIENTE' AND t.fechaProgramada <= :ahora"
            + " AND t.tipo <> com.molinero.bodega.tarea.TipoTarea.QUIMICOS_CONTROLES ORDER BY t.fechaProgramada ASC")
    List<TareaProgramada> findPendientesParaEjecutar(LocalDateTime ahora);

    /** Bloquea la fila: el planificador no puede empezar a ejecutar la tarea mientras se edita. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TareaProgramada t WHERE t.id = :id")
    Optional<TareaProgramada> findByIdParaEditar(@Param("id") Long id);

    List<TareaProgramada> findByEstado(EstadoTarea estado);

    /** Si la regla tiene ya una tarea sin terminar (pendiente o en proceso): como mucho una a la vez. */
    @Query("SELECT COUNT(t) > 0 FROM TareaProgramada t WHERE t.recurrenteId = :recurrenteId"
            + " AND t.estado IN ('PENDIENTE', 'EN_PROCESO')")
    boolean tieneSinTerminar(Long recurrenteId);

    long countByEstadoAndVinoId(EstadoTarea estado, Long vinoId);

    long countByEstadoAndBarricaId(EstadoTarea estado, Long barricaId);

    long countByEstadoAndBarricaDestinoId(EstadoTarea estado, Long barricaDestinoId);

    long countByEstadoAndCorchoId(EstadoTarea estado, Long corchoId);

    long countByEstadoAndCanulaId(EstadoTarea estado, Long canulaId);

    @Query("SELECT COUNT(t) FROM TareaProgramada t WHERE t.estado = :estado AND (t.etiquetaDelanteraId = :id OR t.etiquetaTraseraId = :id)")
    long contarConEtiqueta(@Param("estado") EstadoTarea estado, @Param("id") Long etiquetaId);

    /**
     * Pasa a ERROR las tareas que quedaron EN_PROCESO, con el motivo. Solo es seguro al arrancar y con una única
     * instancia: con varias, podría marcar una tarea que otra instancia está ejecutando de verdad.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE TareaProgramada t SET t.estado = 'ERROR', t.errorDetalle = :motivo WHERE t.estado = 'EN_PROCESO'")
    int marcarInterrumpidas(@Param("motivo") String motivo);

    /**
     * Cambia el estado solo si la tarea sigue en {@code actual}. Devuelve las filas modificadas (0 o 1),
     * así dos ejecuciones simultáneas de la misma tarea no pueden pasar ambas de PENDIENTE a EN_PROCESO.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE TareaProgramada t SET t.estado = :nuevo WHERE t.id = :id AND t.estado = :actual")
    int cambiarEstado(@Param("id") Long id, @Param("actual") EstadoTarea actual, @Param("nuevo") EstadoTarea nuevo);
}
