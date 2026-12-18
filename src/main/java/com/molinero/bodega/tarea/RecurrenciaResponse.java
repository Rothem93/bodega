package com.molinero.bodega.tarea;

import com.molinero.bodega.tarea.domain.TareaRecurrente;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** @param proxima fecha de la siguiente tarea que se generará (la pendiente, si la hay, ya está creada) */
public record RecurrenciaResponse(
        Long id,
        TipoTarea tipo,
        Long barricaId,
        Long vinoId,
        Long barricaDestinoId,
        BigDecimal litros,
        String observaciones,
        Integer cadaN,
        UnidadRecurrencia unidad,
        LocalDateTime proxima,
        LocalDate hasta,
        boolean activa
) {

    public static RecurrenciaResponse from(TareaRecurrente r) {
        return new RecurrenciaResponse(r.getId(), r.getTipo(), r.getBarricaId(), r.getVinoId(), r.getBarricaDestinoId(),
                r.getLitros(), r.getObservaciones(), r.getCadaN(), r.getUnidad(), r.getProxima(), r.getHasta(),
                r.isActiva());
    }
}
