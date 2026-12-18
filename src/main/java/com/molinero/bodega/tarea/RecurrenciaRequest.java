package com.molinero.bodega.tarea;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Regla que repite una tarea. La primera se programa en {@code tarea.fechaProgramada}; las siguientes, cada
 * {@code cadaN} {@code unidad}, hasta {@code hasta} incluido (sin fin si es nulo).
 */
public record RecurrenciaRequest(
        @NotNull @Valid TareaRequest tarea,
        @NotNull @Min(1) @Max(365) Integer cadaN,
        @NotNull UnidadRecurrencia unidad,
        LocalDate hasta
) {
}
