package com.molinero.bodega.operacion;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Litros perdidos de un recipiente (evaporación, derrame). */
public record MermaRequest(
        @NotNull Long barricaId,
        @NotNull @Positive BigDecimal litros,
        @Size(max = 500) String observaciones
) {
}
