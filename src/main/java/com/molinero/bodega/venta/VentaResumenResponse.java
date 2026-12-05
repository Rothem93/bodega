package com.molinero.bodega.venta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Ventas agregadas por mes y vino en un rango de días (los dos incluidos; nulos = sin límite).
 *
 * @param lineas ordenadas por periodo y nombre de vino
 */
public record VentaResumenResponse(
        LocalDate desde,
        LocalDate hasta,
        int unidades,
        BigDecimal importe,
        List<Linea> lineas
) {

    /**
     * @param periodo mes en formato {@code yyyy-MM}
     * @param vinoId  nulo si la botella vendida no tiene vino o ya no existe
     */
    public record Linea(String periodo, Long vinoId, String vino, int unidades, BigDecimal importe) {
    }
}
