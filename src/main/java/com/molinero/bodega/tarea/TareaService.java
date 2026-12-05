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
    TareaResponse cancelar(Long id);
    List<TareaResponse> findPendientesParaEjecutar();
    TareaResponse ejecutar(Long id);
}
