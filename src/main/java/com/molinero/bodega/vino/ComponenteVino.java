package com.molinero.bodega.vino;

import java.math.BigDecimal;

/** Parte de un vino de coupage: litros de otro vino que entraron en la mezcla. */
public record ComponenteVino(Long vinoId, BigDecimal litros) {
}
