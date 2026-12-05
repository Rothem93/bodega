package com.molinero.bodega.accion;

import java.math.BigDecimal;

public record OpcionTamano(
        String nombre,
        BigDecimal litrosPorBotella,
        int maxBotellas
) {
}
