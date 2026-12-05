package com.molinero.bodega.canula;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record CanulaRequest(
        @NotBlank String nombre,
        @NotNull @PositiveOrZero Integer cantidad,
        @PositiveOrZero Integer umbralWarning,
        Long tipoCanulaId,
        String codigoBarras
) {
}
