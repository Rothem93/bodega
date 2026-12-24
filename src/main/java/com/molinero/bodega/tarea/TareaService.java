package com.molinero.bodega.tarea;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface TareaService {
    Page<TareaResponse> findAll(Pageable pageable);

    /**
     * Tareas filtradas; cada filtro nulo no restringe. {@code desde} y {@code hasta} son días de
     * {@code fechaProgramada}, los dos incluidos.
     */
    Page<TareaResponse> buscar(EstadoTarea estado, TipoTarea tipo, LocalDate desde, LocalDate hasta, Pageable pageable);
    TareaResponse findById(Long id);
    List<TareaResponse> findByEstado(EstadoTarea estado);
    TareaResponse crear(TareaRequest request);

    /**
     * Cambia los datos de una tarea pendiente, con las mismas comprobaciones que al crearla (409 si ya no lo está). Si
     * viene de una regla recurrente solo cambia esta tarea, no la regla.
     */
    TareaResponse actualizar(Long id, TareaRequest request);
    TareaResponse cancelar(Long id);
    List<TareaResponse> findPendientesParaEjecutar();
    TareaResponse ejecutar(Long id);

    /**
     * Completa una tarea de controles pendiente al registrar su análisis, en la transacción de quien llama.
     * 409 si no es de controles, no está pendiente o es de otro recipiente.
     */
    TareaResponse completarControl(Long id, Long barricaId, String referencia);

    /** Crea la regla y su primera tarea (en {@code tarea.fechaProgramada}). */
    RecurrenciaResponse crearRecurrente(RecurrenciaRequest request);

    List<RecurrenciaResponse> recurrentes();

    /** Al reactivarla, la siguiente tarea va en la primera fecha de su cadencia que no haya pasado. */
    RecurrenciaResponse activarRecurrente(Long id, boolean activa);

    /**
     * Genera la siguiente tarea de cada regla activa que no tenga ya una pendiente o en proceso, cada regla en su
     * transacción. Una regla que no puede generar (el recipiente ya no existe…) se desactiva. Devuelve cuántas creó.
     */
    int generarRecurrentes();
}
