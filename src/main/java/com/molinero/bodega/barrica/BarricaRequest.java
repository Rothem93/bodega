package com.molinero.bodega.barrica;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BarricaRequest(
        @NotBlank String nombre,
        @NotNull @Positive BigDecimal capacidad,
        @NotNull @PositiveOrZero BigDecimal cantidad,
        LocalDateTime fechaLlenado,
        LocalDateTime fechaVaciado,
        @PositiveOrZero BigDecimal graduacion,
        @PositiveOrZero BigDecimal umbralWarning,
        Long tipoBarricaId,
        Long vinoId,
        String codigoBarras
) {
}
