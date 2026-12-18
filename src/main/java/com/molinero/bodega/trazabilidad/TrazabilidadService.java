package com.molinero.bodega.trazabilidad;

import java.util.List;

/** Historia de recipientes, vinos y botellas, reunida de operaciones, análisis, movimientos, tareas y embotellados. */
public interface TrazabilidadService {

    /** Línea de tiempo de un recipiente, lo último primero. */
    List<EventoTraza> deBarrica(Long barricaId);

    /** Línea de tiempo de un vino, lo último primero. */
    List<EventoTraza> deVino(Long vinoId);

    /** Composición de un vino de coupage (vacía si no lo es). */
    List<ComponenteTraza> composicion(Long vinoId);

    TrazabilidadBotella deBotella(Long botellaId);
}
