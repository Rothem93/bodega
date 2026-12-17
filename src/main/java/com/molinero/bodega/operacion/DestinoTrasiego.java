package com.molinero.bodega.operacion;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/** Recipiente al que va parte del vino de un trasiego, con los litros que recibe. */
public record DestinoTrasiego(@NotNull Long barricaId, @NotNull @Positive BigDecimal litros) {
}
