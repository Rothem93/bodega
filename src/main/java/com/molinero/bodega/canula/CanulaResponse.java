package com.molinero.bodega.canula;

import com.molinero.bodega.canula.domain.Canula;

public record CanulaResponse(Long id, String nombre, Integer cantidad, Integer umbralWarning, Long tipoCanulaId, String codigoBarras, Long version) {

    public static CanulaResponse from(Canula c) {
        return new CanulaResponse(c.getId(), c.getNombre(), c.getCantidad(), c.getUmbralWarning(), c.getTipoCanulaId(), c.getCodigoBarras(), c.getVersion());
    }
}
