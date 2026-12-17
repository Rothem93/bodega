package com.molinero.bodega.analisis;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface AnalisisService {

    /** Filtros opcionales; fechas con los dos extremos incluidos. */
    Page<AnalisisResponse> buscar(Long barricaId, Long vinoId, LocalDate desde, LocalDate hasta, Pageable pageable);

    AnalisisResponse findById(Long id);

    /**
     * Registra el análisis con el vino que tiene ahora el recipiente (409 si está vacío). Con {@code tareaId}, completa
     * esa tarea de controles (409 si no es de controles, no está pendiente o es de otro recipiente).
     */
    AnalisisResponse crear(AnalisisRequest request);

    /** Corrige valores, fecha, origen u observaciones; el recipiente, el vino y la tarea no cambian. */
    AnalisisResponse actualizar(Long id, AnalisisRequest request);

    void borrar(Long id);

    /** Último análisis de cada recipiente que tiene vino, si alguno de sus valores está fuera de rango. */
    List<AnalisisResponse> ultimosFueraDeRango();

    List<RangoAnalisisResponse> rangos();

    RangoAnalisisResponse crearRango(RangoAnalisisRequest request);

    RangoAnalisisResponse actualizarRango(Long id, RangoAnalisisRequest request);

    void borrarRango(Long id);
}
