package com.molinero.bodega.barrica;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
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
        String codigoBarras,
        TipoRecipiente tipoRecipiente,
        Tostado tostado,
        @Min(1900) @Max(2100) Integer anioBarrica,
        @PositiveOrZero Integer usos,
        @Size(max = 50) String zona,
        @Size(max = 20) String fila,
        @Size(max = 20) String altura
) {

    /** Sin datos de crianza ni ubicación. */
    public BarricaRequest(String nombre, BigDecimal capacidad, BigDecimal cantidad, LocalDateTime fechaLlenado,
                          LocalDateTime fechaVaciado, BigDecimal graduacion, BigDecimal umbralWarning,
                          Long tipoBarricaId, Long vinoId, String codigoBarras, TipoRecipiente tipoRecipiente) {
        this(nombre, capacidad, cantidad, fechaLlenado, fechaVaciado, graduacion, umbralWarning, tipoBarricaId,
                vinoId, codigoBarras, tipoRecipiente, null, null, null, null, null, null);
    }

    /** Sin tipo de recipiente: es una barrica. */
    public BarricaRequest(String nombre, BigDecimal capacidad, BigDecimal cantidad, LocalDateTime fechaLlenado,
                          LocalDateTime fechaVaciado, BigDecimal graduacion, BigDecimal umbralWarning,
                          Long tipoBarricaId, Long vinoId, String codigoBarras) {
        this(nombre, capacidad, cantidad, fechaLlenado, fechaVaciado, graduacion, umbralWarning, tipoBarricaId,
                vinoId, codigoBarras, null);
    }
}
