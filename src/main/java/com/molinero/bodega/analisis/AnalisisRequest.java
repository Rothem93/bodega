package com.molinero.bodega.analisis;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * @param valores parámetros medidos (al menos uno); los que no se midieron no van
 * @param tareaId tarea de controles pendiente que este análisis completa, o nulo
 */
public record AnalisisRequest(
        @NotNull Long barricaId,
        @NotNull LocalDate fecha,
        @NotNull OrigenAnalisis origen,
        @Size(max = 255) String laboratorio,
        Long tareaId,
        @Size(max = 500) String observaciones,
        @NotEmpty Map<ParametroAnalisis, @NotNull @Digits(integer = 8, fraction = 4) BigDecimal> valores
) {
}
