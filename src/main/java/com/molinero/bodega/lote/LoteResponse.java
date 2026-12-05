package com.molinero.bodega.lote;

import com.molinero.bodega.lote.domain.Lote;

public record LoteResponse(
        Long id,
        String codigo,
        Integer anoCosecha,
        String vinedo,
        String variedad,
        String observaciones,
        String codigoBarras
) {

    public static LoteResponse from(Lote l) {
        return new LoteResponse(
                l.getId(), l.getCodigo(), l.getAnoCosecha(),
                l.getVinedo(), l.getVariedad(), l.getObservaciones(), l.getCodigoBarras()
        );
    }
}
