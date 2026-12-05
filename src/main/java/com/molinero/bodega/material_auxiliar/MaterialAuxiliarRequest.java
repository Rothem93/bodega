package com.molinero.bodega.material_auxiliar;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record MaterialAuxiliarRequest(
        @NotBlank String nombre,
        @NotNull @PositiveOrZero Integer cantidad,
        @PositiveOrZero Integer umbralWarning,
        Long tipoMaterialAuxiliarId,
        String codigoBarras
) {
}
