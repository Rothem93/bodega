package com.molinero.bodega.etiqueta.application;

import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.catalogo.UsoCatalogo;
import com.molinero.bodega.etiqueta.infrastructure.persistence.EtiquetaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Impide borrar del catálogo un tipo que usan registros de este módulo. */
@Component
@RequiredArgsConstructor
class UsoCatalogoEtiqueta implements UsoCatalogo {

    private final EtiquetaRepository repositorio;

    @Override
    public long contarUsos(TipoCatalogo catalogo, Long tipoId) {
        return switch (catalogo) {
            case ETIQUETA -> repositorio.countByTipoEtiquetaId(tipoId);
            default -> 0;
        };
    }

    @Override
    public String registros() {
        return "etiquetas";
    }
}
