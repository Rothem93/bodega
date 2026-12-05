package com.molinero.bodega.etiqueta;

import com.molinero.bodega.etiqueta.domain.Etiqueta;

public record EtiquetaResponse(Long id, String nombre, Integer cantidad, Integer umbralWarning, PosicionEtiqueta posicion, Long tipoEtiquetaId, String codigoBarras, Long version) {

    public static EtiquetaResponse from(Etiqueta e) {
        return new EtiquetaResponse(e.getId(), e.getNombre(), e.getCantidad(), e.getUmbralWarning(), e.getPosicion(), e.getTipoEtiquetaId(), e.getCodigoBarras(), e.getVersion());
    }
}
