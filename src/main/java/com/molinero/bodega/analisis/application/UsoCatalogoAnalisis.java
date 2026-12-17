package com.molinero.bodega.analisis.application;

import com.molinero.bodega.analisis.infrastructure.persistence.RangoAnalisisRepository;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.catalogo.UsoCatalogo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Un tipo de vino con rangos de análisis propios no se borra del catálogo. */
@Component
@RequiredArgsConstructor
class UsoCatalogoAnalisis implements UsoCatalogo {

    private final RangoAnalisisRepository repositorio;

    @Override
    public long contarUsos(TipoCatalogo catalogo, Long tipoId) {
        return catalogo == TipoCatalogo.VINO ? repositorio.countByTipoVinoId(tipoId) : 0;
    }

    @Override
    public String registros() {
        return "rangos de análisis";
    }
}
