package com.molinero.bodega.producto_enologico;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProductoEnologicoRequest(
        @NotBlank String nombre,
        @NotNull @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal cantidad,
        LocalDate fechaCaducidad,
        @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal umbralWarning,
        Long tipoProductoEnologicoId,
        String codigoBarras,
        UnidadProducto unidad
) {
    /** Sin unidad: al crear, unidades; al editar, la que tenga la ficha. */
    public ProductoEnologicoRequest(String nombre, BigDecimal cantidad, LocalDate fechaCaducidad, BigDecimal umbralWarning,
                                    Long tipoProductoEnologicoId, String codigoBarras) {
        this(nombre, cantidad, fechaCaducidad, umbralWarning, tipoProductoEnologicoId, codigoBarras, null);
    }
}
