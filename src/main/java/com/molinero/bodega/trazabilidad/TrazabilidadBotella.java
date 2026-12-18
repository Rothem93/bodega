package com.molinero.bodega.trazabilidad;

import com.molinero.bodega.lote.LoteResponse;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Ficha de trazabilidad de una botella: de qué vino, lote y recipiente sale y todo lo que se le hizo a ese vino
 * (y a los que lo forman, si es un coupage) hasta embotellarlo.
 *
 * @param recipientes recipientes por los que pasó el vino según su historial
 */
public record TrazabilidadBotella(
        Long botellaId,
        String codigoBarras,
        LocalDateTime fechaEmbotellado,
        Integer cantidad,
        Long vinoId,
        String vino,
        LoteResponse lote,
        Long barricaId,
        String barrica,
        List<ComponenteTraza> composicion,
        List<String> recipientes,
        List<EventoTraza> eventos
) {
}
