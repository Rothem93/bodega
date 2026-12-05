package com.molinero.bodega.producto_enologico.application;

import com.molinero.bodega.movimiento.GestorStock;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.movimiento.TipoStock;
import com.molinero.bodega.producto_enologico.ProductoEnologicoService;
import com.molinero.bodega.producto_enologico.domain.ProductoEnologico;
import com.molinero.bodega.producto_enologico.infrastructure.persistence.ProductoEnologicoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

/** Entradas y ajustes genéricos de {@code /api/movimientos} sobre este módulo. */
@Component
@RequiredArgsConstructor
class StockProductoEnologico implements GestorStock {

    private final ProductoEnologicoRepository repository;
    private final ProductoEnologicoService service;

    @Override public TipoStock tipo() { return TipoStock.PRODUCTO_ENOLOGICO; }

    @Override public Optional<String> nombre(Long id) { return repository.findById(id).map(ProductoEnologico::getNombre); }

    @Override public void entrada(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        service.incrementarCantidad(id, cantidad.intValueExact(), origen);
    }

    @Override public void fijar(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        service.fijarCantidad(id, cantidad.intValueExact(), origen);
    }
}
