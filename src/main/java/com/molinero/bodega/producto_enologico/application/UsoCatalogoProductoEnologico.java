package com.molinero.bodega.producto_enologico.application;

import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.catalogo.UsoCatalogo;
import com.molinero.bodega.producto_enologico.infrastructure.persistence.ProductoEnologicoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Impide borrar del catálogo un tipo que usan registros de este módulo. */
@Component
@RequiredArgsConstructor
class UsoCatalogoProductoEnologico implements UsoCatalogo {

    private final ProductoEnologicoRepository repositorio;

    @Override
    public long contarUsos(TipoCatalogo catalogo, Long tipoId) {
        return switch (catalogo) {
            case PRODUCTO_ENOLOGICO -> repositorio.countByTipoProductoEnologicoId(tipoId);
            default -> 0;
        };
    }

    @Override
    public String registros() {
        return "productos enológicos";
    }
}
