package com.molinero.bodega.analisis;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * @param vinoId      vino que tenía el recipiente al analizarlo
 * @param fueraDeRango valores fuera de los rangos vigentes (se calculan al leer, con los rangos de ahora)
 */
public record AnalisisResponse(
        Long id,
        Long barricaId,
        Long vinoId,
        LocalDate fecha,
        OrigenAnalisis origen,
        String laboratorio,
        Long tareaId,
        String observaciones,
        String usuario,
        Map<ParametroAnalisis, BigDecimal> valores,
        List<FueraDeRango> fueraDeRango
) {
}
