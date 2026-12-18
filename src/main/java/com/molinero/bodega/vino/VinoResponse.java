package com.molinero.bodega.vino;

import com.molinero.bodega.vino.domain.Vino;

import java.math.BigDecimal;

public record VinoResponse(Long id, String nombre, String descripcion, BigDecimal coste,
                           Long tipoUvaId, Long tipoVinoId, Long loteId, String codigoBarras, Integer mesesCrianza) {

    /** Sin crianza objetivo. */
    public VinoResponse(Long id, String nombre, String descripcion, BigDecimal coste, Long tipoUvaId, Long tipoVinoId,
                        Long loteId, String codigoBarras) {
        this(id, nombre, descripcion, coste, tipoUvaId, tipoVinoId, loteId, codigoBarras, null);
    }

    public static VinoResponse from(Vino v) {
        return new VinoResponse(v.getId(), v.getNombre(), v.getDescripcion(), v.getCoste(),
                v.getTipoUvaId(), v.getTipoVinoId(), v.getLoteId(), v.getCodigoBarras(), v.getMesesCrianza());
    }
}
