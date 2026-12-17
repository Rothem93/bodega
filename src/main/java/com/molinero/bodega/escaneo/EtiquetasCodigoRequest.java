package com.molinero.bodega.escaneo;

import com.molinero.bodega.codigobarras.TipoCodigo;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Fichas de un tipo cuyas etiquetas se van a imprimir. */
public record EtiquetasCodigoRequest(
        @NotNull TipoCodigo tipo,
        @NotEmpty @Size(max = 500) List<@NotNull Long> ids
) {
}
