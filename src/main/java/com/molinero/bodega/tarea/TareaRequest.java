package com.molinero.bodega.tarea;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Petición para programar una tarea. Qué campos son obligatorios depende de {@code tipo} (ver {@link TareaRequestValida}).
 * Se admite una {@code fechaProgramada} pasada: la tarea se ejecuta en la siguiente pasada del planificador.
 *
 * @param barricaId        barrica sobre la que se actúa; en EMBOTELLADO, la barrica de la que sale el vino
 * @param vinoId           LLENADO: vino con el que se llena la barrica; EMBOTELLADO: vino que se embotella
 * @param barricaDestinoId TRASIEGO: recipiente al que va el vino (obligatorio)
 * @param litros           LLENADO: litros a cargar; nulo para llenar la barrica hasta su capacidad. TRASIEGO: litros a
 *                         pasar; nulo para pasarlo todo
 * @param cantidadBotellas EMBOTELLADO: número de botellas (obligatorio)
 * @param litrosPorBotella EMBOTELLADO: tamaño de botella en litros; nulo para 0,75 L
 */
@TareaRequestValida
public record TareaRequest(
        @NotNull TipoTarea tipo,
        @NotNull LocalDateTime fechaProgramada,
        Long barricaId,
        Long vinoId,
        @Positive BigDecimal litros,
        @Positive Integer cantidadBotellas,
        @Positive BigDecimal litrosPorBotella,
        Long corchoId,
        Long canulaId,
        Long etiquetaDelanteraId,
        Long etiquetaTraseraId,
        String observaciones,
        Long barricaDestinoId
) {

    /** Sin recipiente de destino: todas las tareas salvo TRASIEGO. */
    public TareaRequest(TipoTarea tipo, LocalDateTime fechaProgramada, Long barricaId, Long vinoId, BigDecimal litros,
                        Integer cantidadBotellas, BigDecimal litrosPorBotella, Long corchoId, Long canulaId,
                        Long etiquetaDelanteraId, Long etiquetaTraseraId, String observaciones) {
        this(tipo, fechaProgramada, barricaId, vinoId, litros, cantidadBotellas, litrosPorBotella, corchoId, canulaId,
                etiquetaDelanteraId, etiquetaTraseraId, observaciones, null);
    }
}
