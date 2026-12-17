package com.molinero.bodega.operacion.application;

import com.molinero.bodega.operacion.infrastructure.persistence.OperacionBodegaRepository;
import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsoEntidad;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Un producto enológico usado en un tratamiento no se borra (se perdería qué se añadió a cada recipiente). Los
 * recipientes sí: su historial de operaciones, como el de movimientos, no cuenta como uso.
 */
@Component
@RequiredArgsConstructor
class UsoEntidadOperacion implements UsoEntidad {

    private final OperacionBodegaRepository repository;

    @Override
    public long contarUsos(Referenciable entidad, Long id) {
        return entidad == Referenciable.PRODUCTO_ENOLOGICO ? repository.countByProductoEnologicoId(id) : 0;
    }

    @Override
    public String registros() {
        return "tratamientos";
    }
}
