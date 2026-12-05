package com.molinero.bodega.producto_enologico;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

public record ProductoEnologicoRequest(
        @NotBlank String nombre,
        @NotNull @PositiveOrZero Integer cantidad,
        LocalDate fechaCaducidad,
        @PositiveOrZero Integer umbralWarning,
        Long tipoProductoEnologicoId,
        String codigoBarras
) {
}
