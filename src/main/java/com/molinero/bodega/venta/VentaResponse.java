package com.molinero.bodega.venta;

import com.molinero.bodega.venta.domain.Venta;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VentaResponse(
        Long id,
        LocalDateTime fecha,
        Long botellaId,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal precioTotal,
        String observaciones
) {

    public static VentaResponse from(Venta v) {
        BigDecimal total = v.getPrecioUnitario().multiply(BigDecimal.valueOf(v.getCantidad()));
        return new VentaResponse(
                v.getId(), v.getFecha(), v.getBotellaId(), v.getCantidad(),
                v.getPrecioUnitario(), total, v.getObservaciones()
        );
    }
}
