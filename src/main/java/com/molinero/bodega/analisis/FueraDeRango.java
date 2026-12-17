package com.molinero.bodega.analisis;

import java.math.BigDecimal;

/** Un valor del análisis fuera del rango de referencia que le corresponde (mínimo o máximo nulos: sin límite). */
public record FueraDeRango(ParametroAnalisis parametro, BigDecimal valor, BigDecimal minimo, BigDecimal maximo) {
}
