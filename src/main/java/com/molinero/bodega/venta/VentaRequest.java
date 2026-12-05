package com.molinero.bodega.venta;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record VentaRequest(
        @NotNull Long botellaId,
        @NotNull @Positive Integer cantidad,
        @NotNull @PositiveOrZero BigDecimal precioUnitario,
        String observaciones
) {
}
