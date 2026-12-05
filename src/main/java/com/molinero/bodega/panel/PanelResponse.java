package com.molinero.bodega.panel;

import com.molinero.bodega.barrica.BarricaResponse;
import com.molinero.bodega.producto_enologico.ProductoEnologicoResponse;
import com.molinero.bodega.tarea.TareaResponse;

import java.time.LocalDate;
import java.util.List;

/**
 * @param tareasConError       las más recientes, como mucho {@code bodega.panel.max-tareas-error}
 * @param totalTareasConError  todas las que están en ERROR, aunque la lista vaya recortada
 * @param tareasPendientesHoy  pendientes programadas hasta el final de hoy, incluidas las vencidas que no se han ejecutado
 */
public record PanelResponse(
        LocalDate fecha,
        List<BarricaResponse> barricasBajoUmbral,
        List<StockBajo> stockBajo,
        List<ProductoEnologicoResponse> productosCaducados,
        List<ProductoEnologicoResponse> productosPorCaducar,
        List<TareaResponse> tareasConError,
        long totalTareasConError,
        List<TareaResponse> tareasPendientesHoy
) {
}
