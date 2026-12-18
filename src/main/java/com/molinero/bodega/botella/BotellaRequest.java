package com.molinero.bodega.botella;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record BotellaRequest(
        LocalDateTime fechaEmbotellado,
        LocalDate fechaParaVenta,
        @NotNull @PositiveOrZero Integer cantidad,
        Long vinoId,
        Long tipoUvaId,
        Long tipoBarricaId,
        Long tipoCorchoId,
        Long tipoVinoId,
        Long tipoCanulaId,
        Long etiquetaDelanteraId,
        Long etiquetaTraseraId,
        String codigoBarras,
        Long barricaId
) {

    /** Sin recipiente de origen (alta a mano). */
    public BotellaRequest(LocalDateTime fechaEmbotellado, LocalDate fechaParaVenta, Integer cantidad, Long vinoId,
                          Long tipoUvaId, Long tipoBarricaId, Long tipoCorchoId, Long tipoVinoId, Long tipoCanulaId,
                          Long etiquetaDelanteraId, Long etiquetaTraseraId, String codigoBarras) {
        this(fechaEmbotellado, fechaParaVenta, cantidad, vinoId, tipoUvaId, tipoBarricaId, tipoCorchoId, tipoVinoId,
                tipoCanulaId, etiquetaDelanteraId, etiquetaTraseraId, codigoBarras, null);
    }
}
