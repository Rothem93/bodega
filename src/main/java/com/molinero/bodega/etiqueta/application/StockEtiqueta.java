package com.molinero.bodega.etiqueta.application;

import com.molinero.bodega.movimiento.GestorStock;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.movimiento.TipoStock;
import com.molinero.bodega.etiqueta.EtiquetaService;
import com.molinero.bodega.etiqueta.domain.Etiqueta;
import com.molinero.bodega.etiqueta.infrastructure.persistence.EtiquetaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

/** Entradas y ajustes genéricos de {@code /api/movimientos} sobre este módulo. */
@Component
@RequiredArgsConstructor
class StockEtiqueta implements GestorStock {

    private final EtiquetaRepository repository;
    private final EtiquetaService service;

    @Override public TipoStock tipo() { return TipoStock.ETIQUETA; }

    @Override public Optional<String> nombre(Long id) { return repository.findById(id).map(Etiqueta::getNombre); }

    @Override public void entrada(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        service.incrementarCantidad(id, cantidad.intValueExact(), origen);
    }

    @Override public void fijar(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        service.fijarCantidad(id, cantidad.intValueExact(), origen);
    }
}
