package com.molinero.bodega.botella.application;

import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.botella.infrastructure.persistence.BotellaRepository;
import com.molinero.bodega.movimiento.GestorStock;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.movimiento.TipoStock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

/** Entradas y ajustes genéricos de {@code /api/movimientos} sobre las botellas. */
@Component
@RequiredArgsConstructor
class StockBotella implements GestorStock {

    private final BotellaRepository repository;
    private final BotellaService service;

    @Override public TipoStock tipo() { return TipoStock.BOTELLA; }

    /** Las botellas no tienen nombre: su código (BOT-000012) o su id. */
    @Override public Optional<String> nombre(Long id) {
        return repository.findById(id).map(b -> b.getCodigoBarras() != null ? b.getCodigoBarras() : "#" + b.getId());
    }

    @Override public void entrada(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        service.incrementarCantidad(id, cantidad.intValueExact(), origen);
    }

    @Override public void fijar(Long id, BigDecimal cantidad, OrigenMovimiento origen) {
        service.fijarCantidad(id, cantidad.intValueExact(), origen);
    }
}
