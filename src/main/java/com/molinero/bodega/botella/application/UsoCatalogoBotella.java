package com.molinero.bodega.botella.application;

import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.catalogo.UsoCatalogo;
import com.molinero.bodega.botella.infrastructure.persistence.BotellaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Impide borrar del catálogo un tipo que usan registros de este módulo. */
@Component
@RequiredArgsConstructor
class UsoCatalogoBotella implements UsoCatalogo {

    private final BotellaRepository repositorio;

    @Override
    public long contarUsos(TipoCatalogo catalogo, Long tipoId) {
        return switch (catalogo) {
            case UVA -> repositorio.countByTipoUvaId(tipoId);
            case BARRICA -> repositorio.countByTipoBarricaId(tipoId);
            case CORCHO -> repositorio.countByTipoCorchoId(tipoId);
            case VINO -> repositorio.countByTipoVinoId(tipoId);
            case CANULA -> repositorio.countByTipoCanulaId(tipoId);
            default -> 0;
        };
    }

    @Override
    public String registros() {
        return "botellas";
    }
}
