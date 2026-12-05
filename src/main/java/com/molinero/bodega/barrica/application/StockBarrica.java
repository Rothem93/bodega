package com.molinero.bodega.barrica.application;

import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.domain.Barrica;
import com.molinero.bodega.barrica.infrastructure.persistence.BarricaRepository;
import com.molinero.bodega.movimiento.GestorStock;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.movimiento.TipoStock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Ajustes genéricos de {@code /api/movimientos} sobre las barricas (merma, recuento). Las entradas no se admiten:
 * el vino entra con una tarea de llenado, que fija también qué vino contiene.
 */
@Component
@RequiredArgsConstructor
class StockBarrica implements GestorStock {

    private final BarricaRepository repository;
    private final BarricaService service;

    @Override public TipoStock tipo() { return TipoStock.BARRICA; }

    @Override public Optional<String> nombre(Long id) { return repository.findById(id).map(Barrica::getNombre); }

    @Override public void entrada(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        throw new IllegalStateException("Las barricas no admiten entradas: se llenan con una tarea de llenado");
    }

    @Override public void fijar(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        service.fijarCantidad(id, cantidad, origen);
    }
}
