package com.molinero.bodega.movimiento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Recuento de inventario: el stock pasa a ser {@code cantidadContada}. El motivo es obligatorio. */
public record AjusteStockRequest(
        @NotNull TipoStock tipo,
        @NotNull Long entidadId,
        @NotNull @PositiveOrZero BigDecimal cantidadContada,
        @NotBlank @Size(max = 500) String observaciones
) {
}
