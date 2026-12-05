package com.molinero.bodega.catalogo;

import com.molinero.bodega.catalogo.domain.TipoBase;

public record CatalogoResponse(Long id, String nombre) {

    public static CatalogoResponse from(TipoBase tipo) {
        return new CatalogoResponse(tipo.getId(), tipo.getNombre());
    }
}
