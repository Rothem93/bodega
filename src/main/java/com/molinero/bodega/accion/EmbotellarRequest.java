package com.molinero.bodega.accion;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * Petición de embotellado. El tipo de uva y el tipo de vino no se piden: salen del vino, para que las botellas no
 * puedan contradecirlo. La barrica la elige el cliente porque un vino puede estar en varias; tiene que contener ese vino.
 */
public record EmbotellarRequest(
        @NotNull Long vinoId,
        @NotNull Long barricaId,
        @NotNull @Positive Integer cantidadBotellas,
        @NotNull Long corchoId,
        @NotNull Long canulaId,
        @NotNull Long etiquetaDelanteraId,
        @NotNull Long etiquetaTraseraId,
        @Positive BigDecimal litrosPorBotella
) {

    public BigDecimal litrosPorBotellaOrDefault() {
        return litrosPorBotella != null ? litrosPorBotella : new BigDecimal("0.75");
    }
}
