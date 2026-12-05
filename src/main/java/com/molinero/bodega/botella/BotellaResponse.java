package com.molinero.bodega.botella;

import com.molinero.bodega.botella.domain.Botella;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record BotellaResponse(
        Long id,
        LocalDateTime fechaEmbotellado,
        LocalDate fechaParaVenta,
        Integer cantidad,
        Long vinoId,
        Long tipoUvaId,
        Long tipoBarricaId,
        Long tipoCorchoId,
        Long tipoVinoId,
        Long tipoCanulaId,
        Long etiquetaDelanteraId,
        Long etiquetaTraseraId,
        String codigoBarras,
        Long version
) {

    public static BotellaResponse from(Botella b) {
        return new BotellaResponse(
                b.getId(), b.getFechaEmbotellado(), b.getFechaParaVenta(), b.getCantidad(),
                b.getVinoId(), b.getTipoUvaId(), b.getTipoBarricaId(), b.getTipoCorchoId(),
                b.getTipoVinoId(), b.getTipoCanulaId(), b.getEtiquetaDelanteraId(), b.getEtiquetaTraseraId(),
                b.getCodigoBarras(), b.getVersion()
        );
    }
}
