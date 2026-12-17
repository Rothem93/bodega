package com.molinero.bodega.tarea;

public enum TipoTarea {
    VACIADO,
    LLENADO,
    QUIMICOS_CONTROLES,
    LIMPIADO,
    EMBOTELLADO,
    /** Pasa el vino de {@code barricaId} a {@code barricaDestinoId}: {@code litros}, o todo si es nulo. */
    TRASIEGO
}
