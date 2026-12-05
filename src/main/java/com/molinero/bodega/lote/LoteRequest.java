package com.molinero.bodega.lote;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record LoteRequest(
        @NotBlank String codigo,
        @NotNull Integer anoCosecha,
        String vinedo,
        String variedad,
        String observaciones,
        String codigoBarras
) {
}
