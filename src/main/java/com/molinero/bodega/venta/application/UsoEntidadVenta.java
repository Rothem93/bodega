package com.molinero.bodega.venta.application;

import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsoEntidad;
import com.molinero.bodega.venta.infrastructure.persistence.VentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Borrar una venta devuelve el stock a su botella: la botella no se puede borrar mientras tenga ventas. */
@Component
@RequiredArgsConstructor
class UsoEntidadVenta implements UsoEntidad {

    private final VentaRepository repository;

    @Override
    public long contarUsos(Referenciable entidad, Long id) {
        return entidad == Referenciable.BOTELLA ? repository.countByBotellaId(id) : 0;
    }

    @Override
    public String registros() {
        return "ventas";
    }
}
