package com.molinero.bodega.etiqueta;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record EtiquetaRequest(
        @NotBlank String nombre,
        @NotNull @PositiveOrZero Integer cantidad,
        @PositiveOrZero Integer umbralWarning,
        @NotNull PosicionEtiqueta posicion,
        Long tipoEtiquetaId,
        String codigoBarras
) {
}
