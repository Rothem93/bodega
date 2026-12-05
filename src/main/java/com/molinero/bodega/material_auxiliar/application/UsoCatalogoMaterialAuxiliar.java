package com.molinero.bodega.material_auxiliar.application;

import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.catalogo.UsoCatalogo;
import com.molinero.bodega.material_auxiliar.infrastructure.persistence.MaterialAuxiliarRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Impide borrar del catálogo un tipo que usan registros de este módulo. */
@Component
@RequiredArgsConstructor
class UsoCatalogoMaterialAuxiliar implements UsoCatalogo {

    private final MaterialAuxiliarRepository repositorio;

    @Override
    public long contarUsos(TipoCatalogo catalogo, Long tipoId) {
        return switch (catalogo) {
            case MATERIAL_AUXILIAR -> repositorio.countByTipoMaterialAuxiliarId(tipoId);
            default -> 0;
        };
    }

    @Override
    public String registros() {
        return "materiales auxiliares";
    }
}
