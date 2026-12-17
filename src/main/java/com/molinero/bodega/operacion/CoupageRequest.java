package com.molinero.bodega.operacion;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Coupage: saca de cada origen sus litros y llena los destinos con la mezcla. La suma de orígenes debe ser la de
 * destinos (la merma, si la hay, se apunta aparte con una operación de merma).
 */
public record CoupageRequest(
        @NotNull @Valid VinoCoupage vino,
        @NotEmpty @Size(max = 20) List<@Valid @NotNull DestinoTrasiego> origenes,
        @NotEmpty @Size(max = 20) List<@Valid @NotNull DestinoTrasiego> destinos,
        @Size(max = 500) String observaciones
) {
}
