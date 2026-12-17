package com.molinero.bodega.operacion;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * Pasar vino de un recipiente a otros. Del origen salen los litros de todos los destinos más la merma.
 *
 * @param mermaLitros   vino que se pierde (posos, derrame); nulo o 0 si no hay
 * @param observaciones texto libre para el historial
 */
public record TrasiegoRequest(
        @NotNull Long barricaOrigenId,
        @NotEmpty @Size(max = 20) List<@Valid @NotNull DestinoTrasiego> destinos,
        @PositiveOrZero BigDecimal mermaLitros,
        @Size(max = 500) String observaciones
) {
}
