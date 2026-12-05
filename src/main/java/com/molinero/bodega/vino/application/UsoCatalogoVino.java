package com.molinero.bodega.vino.application;

import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.catalogo.UsoCatalogo;
import com.molinero.bodega.vino.infrastructure.persistence.VinoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Impide borrar del catálogo un tipo que usan registros de este módulo. */
@Component
@RequiredArgsConstructor
class UsoCatalogoVino implements UsoCatalogo {

    private final VinoRepository repositorio;

    @Override
    public long contarUsos(TipoCatalogo catalogo, Long tipoId) {
        return switch (catalogo) {
            case UVA -> repositorio.countByTipoUvaId(tipoId);
            case VINO -> repositorio.countByTipoVinoId(tipoId);
            default -> 0;
        };
    }

    @Override
    public String registros() {
        return "vinos";
    }
}
