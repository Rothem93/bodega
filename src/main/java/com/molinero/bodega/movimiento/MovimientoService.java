package com.molinero.bodega.movimiento;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface MovimientoService {

    /**
     * Apunta un cambio de stock. Lo llama el servicio dueño del stock dentro de su transacción, así que si la operación
     * falla el movimiento tampoco queda. Un cambio de 0 no se registra.
     *
     * @param cambio     diferencia con signo (negativa si sale stock)
     * @param resultante cantidad tras el cambio
     */
    void registrar(TipoStock tipo, Long entidadId, BigDecimal cambio, BigDecimal resultante, OrigenMovimiento origen);

    /** Filtros opcionales; fechas ISO con ambos extremos incluidos. Más recientes primero. */
    Page<MovimientoResponse> buscar(TipoStock tipo, Long entidadId, MotivoMovimiento motivo, LocalDate desde,
                                    LocalDate hasta, Pageable pageable);

    /** 409 si el tipo no admite entradas (barrica: se llena con una tarea de llenado). */
    MovimientoResponse entrada(EntradaStockRequest request);

    MovimientoResponse ajuste(AjusteStockRequest request);
}
