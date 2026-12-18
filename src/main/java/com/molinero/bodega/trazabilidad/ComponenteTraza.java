package com.molinero.bodega.trazabilidad;

import java.math.BigDecimal;

/** Vino que entró en un coupage, con sus litros y su parte del total. */
public record ComponenteTraza(Long vinoId, String vino, BigDecimal litros, BigDecimal porcentaje) {
}
