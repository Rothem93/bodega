package com.molinero.bodega.corcho;

import com.molinero.bodega.corcho.domain.Corcho;

public record CorchoResponse(Long id, String nombre, Integer cantidad, Integer umbralWarning, Long tipoCorchoId, String codigoBarras, Long version) {

    public static CorchoResponse from(Corcho c) {
        return new CorchoResponse(c.getId(), c.getNombre(), c.getCantidad(), c.getUmbralWarning(), c.getTipoCorchoId(), c.getCodigoBarras(), c.getVersion());
    }
}
