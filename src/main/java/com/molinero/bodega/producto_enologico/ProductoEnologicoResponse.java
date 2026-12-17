package com.molinero.bodega.producto_enologico;

import com.molinero.bodega.producto_enologico.domain.ProductoEnologico;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProductoEnologicoResponse(
        Long id,
        String nombre,
        BigDecimal cantidad,
        LocalDate fechaCaducidad,
        BigDecimal umbralWarning,
        Long tipoProductoEnologicoId,
        String codigoBarras,
        Long version,
        UnidadProducto unidad
) {

    public static ProductoEnologicoResponse from(ProductoEnologico p) {
        return new ProductoEnologicoResponse(
                p.getId(), p.getNombre(), p.getCantidad(), p.getFechaCaducidad(),
                p.getUmbralWarning(), p.getTipoProductoEnologicoId(), p.getCodigoBarras(), p.getVersion(), p.getUnidad());
    }
}
