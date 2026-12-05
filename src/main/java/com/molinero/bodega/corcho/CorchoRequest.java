package com.molinero.bodega.corcho;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record CorchoRequest(
        @NotBlank String nombre,
        @NotNull @PositiveOrZero Integer cantidad,
        @PositiveOrZero Integer umbralWarning,
        Long tipoCorchoId,
        String codigoBarras
) {
}
