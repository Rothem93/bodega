package com.molinero.bodega.producto_enologico;

import com.molinero.bodega.producto_enologico.domain.ProductoEnologico;

import java.time.LocalDate;

public record ProductoEnologicoResponse(
        Long id,
        String nombre,
        Integer cantidad,
        LocalDate fechaCaducidad,
        Integer umbralWarning,
        Long tipoProductoEnologicoId,
        String codigoBarras,
        Long version
) {

    public static ProductoEnologicoResponse from(ProductoEnologico p) {
        return new ProductoEnologicoResponse(
                p.getId(), p.getNombre(), p.getCantidad(), p.getFechaCaducidad(),
                p.getUmbralWarning(), p.getTipoProductoEnologicoId(), p.getCodigoBarras(), p.getVersion());
    }
}
