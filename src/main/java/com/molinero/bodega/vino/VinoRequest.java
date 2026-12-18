package com.molinero.bodega.vino;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * @param tipoUvaId  tipo de uva del catálogo; se copia a las botellas al embotellar
 * @param tipoVinoId tipo de vino del catálogo; se copia a las botellas al embotellar
 * @param mesesCrianza meses de crianza objetivo; el panel avisa cuando los recipientes del vino los cumplen
 * @param loteId     lote de cosecha del que procede el vino (trazabilidad lote → vino → botella)
 */
public record VinoRequest(
        @NotBlank String nombre,
        String descripcion,
        @NotNull @PositiveOrZero BigDecimal coste,
        Long tipoUvaId,
        Long tipoVinoId,
        Long loteId,
        String codigoBarras,
        @Positive @Max(240) Integer mesesCrianza
) {

    /** Sin crianza objetivo. */
    public VinoRequest(String nombre, String descripcion, BigDecimal coste, Long tipoUvaId, Long tipoVinoId, Long loteId,
                       String codigoBarras) {
        this(nombre, descripcion, coste, tipoUvaId, tipoVinoId, loteId, codigoBarras, null);
    }
}
