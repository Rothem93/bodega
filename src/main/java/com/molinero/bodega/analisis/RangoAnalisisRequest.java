package com.molinero.bodega.analisis;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** {@code tipoVinoId} nulo: rango general. Al menos uno de mínimo o máximo. */
public record RangoAnalisisRequest(
        Long tipoVinoId,
        @NotNull ParametroAnalisis parametro,
        @Digits(integer = 8, fraction = 4) BigDecimal minimo,
        @Digits(integer = 8, fraction = 4) BigDecimal maximo
) {
}
