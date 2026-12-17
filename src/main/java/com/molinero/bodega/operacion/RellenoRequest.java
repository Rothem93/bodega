package com.molinero.bodega.operacion;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Completar recipientes que ya tienen vino con el mismo vino de otro (el "de relleno"). */
public record RellenoRequest(
        @NotNull Long barricaOrigenId,
        @NotEmpty @Size(max = 50) List<@Valid @NotNull DestinoTrasiego> destinos,
        @Size(max = 500) String observaciones
) {
}
