package com.molinero.bodega.movimiento;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Entrada de mercancía: suma {@code cantidad} al stock. {@code referencia}: albarán, proveedor… */
public record EntradaStockRequest(
        @NotNull TipoStock tipo,
        @NotNull Long entidadId,
        @NotNull @Positive BigDecimal cantidad,
        @Size(max = 255) String referencia,
        @Size(max = 500) String observaciones
) {
}
