package com.molinero.bodega.canula.application;

import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.catalogo.UsoCatalogo;
import com.molinero.bodega.canula.infrastructure.persistence.CanulaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Impide borrar del catálogo un tipo que usan registros de este módulo. */
@Component
@RequiredArgsConstructor
class UsoCatalogoCanula implements UsoCatalogo {

    private final CanulaRepository repositorio;

    @Override
    public long contarUsos(TipoCatalogo catalogo, Long tipoId) {
        return switch (catalogo) {
            case CANULA -> repositorio.countByTipoCanulaId(tipoId);
            default -> 0;
        };
    }

    @Override
    public String registros() {
        return "cánulas";
    }
}
