package com.molinero.bodega.panel;

/**
 * Material con la cantidad en su umbral de aviso o por debajo. {@code tipo} es el mismo valor que devuelve el
 * escaneo ({@code corcho}, {@code canula}, {@code etiqueta}, {@code producto_enologico}, {@code material_auxiliar}).
 */
public record StockBajo(String tipo, Long id, String nombre, int cantidad, int umbralWarning) {
}
