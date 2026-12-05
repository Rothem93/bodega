package com.molinero.bodega.barrica.application;

import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.catalogo.UsoCatalogo;
import com.molinero.bodega.barrica.infrastructure.persistence.BarricaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Impide borrar del catálogo un tipo que usan registros de este módulo. */
@Component
@RequiredArgsConstructor
class UsoCatalogoBarrica implements UsoCatalogo {

    private final BarricaRepository repositorio;

    @Override
    public long contarUsos(TipoCatalogo catalogo, Long tipoId) {
        return switch (catalogo) {
            case BARRICA -> repositorio.countByTipoBarricaId(tipoId);
            default -> 0;
        };
    }

    @Override
    public String registros() {
        return "barricas";
    }
}
