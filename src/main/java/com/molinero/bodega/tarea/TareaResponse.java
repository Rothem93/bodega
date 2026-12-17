package com.molinero.bodega.tarea;

import com.molinero.bodega.tarea.domain.TareaProgramada;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TareaResponse(
        Long id,
        TipoTarea tipo,
        EstadoTarea estado,
        LocalDateTime fechaProgramada,
        LocalDateTime fechaEjecucion,
        Long barricaId,
        Long vinoId,
        BigDecimal litros,
        Integer cantidadBotellas,
        BigDecimal litrosPorBotella,
        Long corchoId,
        Long canulaId,
        Long etiquetaDelanteraId,
        Long etiquetaTraseraId,
        String observaciones,
        String errorDetalle,
        Long barricaDestinoId
) {

    public static TareaResponse from(TareaProgramada t) {
        return new TareaResponse(
                t.getId(), t.getTipo(), t.getEstado(), t.getFechaProgramada(),
                t.getFechaEjecucion(), t.getBarricaId(), t.getVinoId(),
                t.getLitros(), t.getCantidadBotellas(), t.getLitrosPorBotella(),
                t.getCorchoId(), t.getCanulaId(), t.getEtiquetaDelanteraId(), t.getEtiquetaTraseraId(),
                t.getObservaciones(), t.getErrorDetalle(), t.getBarricaDestinoId()
        );
    }
}
