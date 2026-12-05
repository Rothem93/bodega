package com.molinero.bodega.material_auxiliar.application;

import com.molinero.bodega.movimiento.GestorStock;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.movimiento.TipoStock;
import com.molinero.bodega.material_auxiliar.MaterialAuxiliarService;
import com.molinero.bodega.material_auxiliar.domain.MaterialAuxiliar;
import com.molinero.bodega.material_auxiliar.infrastructure.persistence.MaterialAuxiliarRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

/** Entradas y ajustes genéricos de {@code /api/movimientos} sobre este módulo. */
@Component
@RequiredArgsConstructor
class StockMaterialAuxiliar implements GestorStock {

    private final MaterialAuxiliarRepository repository;
    private final MaterialAuxiliarService service;

    @Override public TipoStock tipo() { return TipoStock.MATERIAL_AUXILIAR; }

    @Override public Optional<String> nombre(Long id) { return repository.findById(id).map(MaterialAuxiliar::getNombre); }

    @Override public void entrada(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        service.incrementarCantidad(id, cantidad.intValueExact(), origen);
    }

    @Override public void fijar(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        service.fijarCantidad(id, cantidad.intValueExact(), origen);
    }
}
