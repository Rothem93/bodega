package com.molinero.bodega.botella.application;

import com.molinero.bodega.botella.infrastructure.persistence.BotellaRepository;
import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsoEntidad;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Las botellas guardan su vino y sus etiquetas para la trazabilidad: no se borran mientras haya botellas. */
@Component
@RequiredArgsConstructor
class UsoEntidadBotella implements UsoEntidad {

    private final BotellaRepository repository;

    @Override
    public long contarUsos(Referenciable entidad, Long id) {
        return switch (entidad) {
            case VINO -> repository.countByVinoId(id);
            case ETIQUETA -> repository.countByEtiquetaDelanteraIdOrEtiquetaTraseraId(id, id);
            default -> 0;
        };
    }

    @Override
    public String registros() {
        return "botellas";
    }
}
