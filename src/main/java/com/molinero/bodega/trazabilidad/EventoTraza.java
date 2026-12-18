package com.molinero.bodega.trazabilidad;

import java.time.LocalDateTime;

/**
 * Un hecho de la historia de un recipiente, un vino o una botella.
 *
 * @param referencia de dónde sale ("Operación #3", "Análisis #2", "Tarea #4", "Botella #5"…)
 * @param alerta     true en un análisis con valores fuera de rango
 */
public record EventoTraza(
        LocalDateTime fecha,
        TipoEvento tipo,
        Long barricaId,
        String barrica,
        Long vinoId,
        String vino,
        String descripcion,
        String usuario,
        String referencia,
        boolean alerta
) {
}
