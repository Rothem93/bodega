package com.molinero.bodega.corcho.application;

import com.molinero.bodega.movimiento.GestorStock;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.movimiento.TipoStock;
import com.molinero.bodega.corcho.CorchoService;
import com.molinero.bodega.corcho.domain.Corcho;
import com.molinero.bodega.corcho.infrastructure.persistence.CorchoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

/** Entradas y ajustes genéricos de {@code /api/movimientos} sobre este módulo. */
@Component
@RequiredArgsConstructor
class StockCorcho implements GestorStock {

    private final CorchoRepository repository;
    private final CorchoService service;

    @Override public TipoStock tipo() { return TipoStock.CORCHO; }

    @Override public Optional<String> nombre(Long id) { return repository.findById(id).map(Corcho::getNombre); }

    @Override public void entrada(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        service.incrementarCantidad(id, cantidad.intValueExact(), origen);
    }

    @Override public void fijar(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        service.fijarCantidad(id, cantidad.intValueExact(), origen);
    }
}
