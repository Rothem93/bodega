package com.molinero.bodega.barrica.application;

import com.molinero.bodega.barrica.infrastructure.persistence.BarricaRepository;
import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsoEntidad;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Un vino no se borra mientras alguna barrica lo contenga. */
@Component
@RequiredArgsConstructor
class UsoEntidadBarrica implements UsoEntidad {

    private final BarricaRepository repository;

    @Override
    public long contarUsos(Referenciable entidad, Long id) {
        return entidad == Referenciable.VINO ? repository.countByVinoId(id) : 0;
    }

    @Override
    public String registros() {
        return "barricas";
    }
}
