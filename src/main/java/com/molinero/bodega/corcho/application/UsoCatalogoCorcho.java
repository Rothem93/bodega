package com.molinero.bodega.corcho.application;

import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.catalogo.UsoCatalogo;
import com.molinero.bodega.corcho.infrastructure.persistence.CorchoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Impide borrar del catálogo un tipo que usan registros de este módulo. */
@Component
@RequiredArgsConstructor
class UsoCatalogoCorcho implements UsoCatalogo {

    private final CorchoRepository repositorio;

    @Override
    public long contarUsos(TipoCatalogo catalogo, Long tipoId) {
        return switch (catalogo) {
            case CORCHO -> repositorio.countByTipoCorchoId(tipoId);
            default -> 0;
        };
    }

    @Override
    public String registros() {
        return "corchos";
    }
}
