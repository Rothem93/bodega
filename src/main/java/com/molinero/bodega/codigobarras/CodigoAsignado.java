package com.molinero.bodega.codigobarras;

/** A qué entidad apunta un código de barras. */
public record CodigoAsignado(String codigo, TipoCodigo tipo, Long entidadId) {
}
