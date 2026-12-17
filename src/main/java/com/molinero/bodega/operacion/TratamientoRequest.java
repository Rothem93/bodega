package com.molinero.bodega.operacion;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * Tratamiento de varios recipientes con un producto enológico.
 *
 * @param dosis por hectolitro, en la unidad base del producto (g/hL si se cuenta en g o kg, ml/hL si en ml o l,
 *              unidades/hL si en unidades)
 */
public record TratamientoRequest(
        @NotEmpty @Size(max = 100) List<@NotNull Long> barricaIds,
        @NotNull Long productoEnologicoId,
        @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal dosis,
        @Size(max = 500) String observaciones
) {
}
