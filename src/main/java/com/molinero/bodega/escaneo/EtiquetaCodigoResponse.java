package com.molinero.bodega.escaneo;

/**
 * Lo que se imprime en una pegatina.
 *
 * @param tipo    el mismo valor que devuelve el escaneo ({@code corcho}, {@code barrica}…)
 * @param codigo  el código de la ficha; si no tenía, el que se le acaba de asignar
 * @param detalle segunda línea opcional (capacidad, cosecha, vino de la botella…)
 */
public record EtiquetaCodigoResponse(String tipo, Long id, String codigo, String nombre, String detalle) {
}
