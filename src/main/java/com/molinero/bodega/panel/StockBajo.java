package com.molinero.bodega.panel;

import java.math.BigDecimal;

/**
 * Material con la cantidad en su umbral de aviso o por debajo. {@code tipo} es el mismo valor que devuelve el
 * escaneo ({@code corcho}, {@code canula}, {@code etiqueta}, {@code producto_enologico}, {@code material_auxiliar}).
 *
 * @param unidad símbolo de la unidad: "uds" en los materiales, la de la ficha en los productos enológicos
 */
public record StockBajo(String tipo, Long id, String nombre, BigDecimal cantidad, BigDecimal umbralWarning, String unidad) {

    public StockBajo(String tipo, Long id, String nombre, int cantidad, int umbralWarning) {
        this(tipo, id, nombre, BigDecimal.valueOf(cantidad), BigDecimal.valueOf(umbralWarning), "uds");
    }
}
