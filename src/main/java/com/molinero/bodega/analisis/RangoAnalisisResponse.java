package com.molinero.bodega.analisis;

import java.math.BigDecimal;

public record RangoAnalisisResponse(Long id, Long tipoVinoId, ParametroAnalisis parametro, BigDecimal minimo,
                                    BigDecimal maximo) {
}
