package com.molinero.bodega.vino.application;

import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsoEntidad;
import com.molinero.bodega.vino.infrastructure.persistence.VinoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Un lote no se borra mientras algún vino lo tenga, ni un vino mientras forme parte de un coupage. */
@Component
@RequiredArgsConstructor
class UsoEntidadVino implements UsoEntidad {

    private final VinoRepository repository;

    @Override
    public long contarUsos(Referenciable entidad, Long id) {
        return switch (entidad) {
            case LOTE -> repository.countByLoteId(id);
            case VINO -> repository.countConComponente(id);
            default -> 0;
        };
    }

    @Override
    public String registros() {
        return "vinos";
    }
}
