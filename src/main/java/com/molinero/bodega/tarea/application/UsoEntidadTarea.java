package com.molinero.bodega.tarea.application;

import com.molinero.bodega.tarea.infrastructure.persistence.TareaRecurrenteRepository;
import com.molinero.bodega.tarea.EstadoTarea;
import com.molinero.bodega.tarea.infrastructure.persistence.TareaProgramadaRepository;
import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsoEntidad;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Solo cuentan las tareas pendientes: fallarían al ejecutarse sin la entidad. Las ya ejecutadas, canceladas o en
 * error son historial y no impiden borrar.
 */
@Component
@RequiredArgsConstructor
class UsoEntidadTarea implements UsoEntidad {

    private static final EstadoTarea PENDIENTE = EstadoTarea.PENDIENTE;

    private final TareaProgramadaRepository repository;
    private final TareaRecurrenteRepository recurrentes;

    @Override
    public long contarUsos(Referenciable entidad, Long id) {
        return switch (entidad) {
            case VINO -> repository.countByEstadoAndVinoId(PENDIENTE, id);
            case BARRICA -> repository.countByEstadoAndBarricaId(PENDIENTE, id)
                    + repository.countByEstadoAndBarricaDestinoId(PENDIENTE, id)
                    // Una regla activa sobre el recipiente fallaría al generar la siguiente.
                    + recurrentes.countByActivaTrueAndBarricaId(id) + recurrentes.countByActivaTrueAndBarricaDestinoId(id);
            case CORCHO -> repository.countByEstadoAndCorchoId(PENDIENTE, id);
            case CANULA -> repository.countByEstadoAndCanulaId(PENDIENTE, id);
            case ETIQUETA -> repository.contarConEtiqueta(PENDIENTE, id);
            case BOTELLA, LOTE, PRODUCTO_ENOLOGICO -> 0;
        };
    }

    @Override
    public String registros() {
        return "tareas pendientes";
    }
}
