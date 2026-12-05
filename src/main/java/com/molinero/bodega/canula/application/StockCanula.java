package com.molinero.bodega.canula.application;

import com.molinero.bodega.movimiento.GestorStock;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.movimiento.TipoStock;
import com.molinero.bodega.canula.CanulaService;
import com.molinero.bodega.canula.domain.Canula;
import com.molinero.bodega.canula.infrastructure.persistence.CanulaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

/** Entradas y ajustes genéricos de {@code /api/movimientos} sobre este módulo. */
@Component
@RequiredArgsConstructor
class StockCanula implements GestorStock {

    private final CanulaRepository repository;
    private final CanulaService service;

    @Override public TipoStock tipo() { return TipoStock.CANULA; }

    @Override public Optional<String> nombre(Long id) { return repository.findById(id).map(Canula::getNombre); }

    @Override public void entrada(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        service.incrementarCantidad(id, cantidad.intValueExact(), origen);
    }

    @Override public void fijar(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        service.fijarCantidad(id, cantidad.intValueExact(), origen);
    }
}
