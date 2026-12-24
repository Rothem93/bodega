package com.molinero.bodega.escaneo;

import com.molinero.bodega.codigobarras.TipoCodigo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Código de un paquete recibido y la ficha de material, sin código todavía, a la que corresponde. */
public record AsociarCodigoRequest(
        @NotNull TipoCodigo tipo,
        @NotNull Long entidadId,
        @NotBlank @Size(max = 255) String codigo
) {
}
