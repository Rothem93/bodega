package com.molinero.bodega.vino;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * @param tipoUvaId  tipo de uva del catálogo; se copia a las botellas al embotellar
 * @param tipoVinoId tipo de vino del catálogo; se copia a las botellas al embotellar
 * @param loteId     lote de cosecha del que procede el vino (trazabilidad lote → vino → botella)
 */
public record VinoRequest(
        @NotBlank String nombre,
        String descripcion,
        @NotNull @PositiveOrZero BigDecimal coste,
        Long tipoUvaId,
        Long tipoVinoId,
        Long loteId,
        String codigoBarras
) {
}
