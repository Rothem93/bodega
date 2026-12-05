package com.molinero.bodega.escaneo;

public record EscaneoResponse(
        String tipo,
        Long id,
        String nombre,
        Object detalle
) {
}
