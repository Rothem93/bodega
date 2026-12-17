package com.molinero.bodega.operacion;

/** Operaciones de bodega sobre el vino de los recipientes. */
public enum TipoOperacion {
    /** Pasar el vino de un recipiente a otros (vacíos o con el mismo vino). */
    TRASIEGO,
    /** Completar recipientes con vino del mismo, sacado de otro (la evaporación los va dejando sin llenar). */
    RELLENO,
    /** Vino perdido de un recipiente: evaporación, derrame, posos. */
    MERMA,
    /** Mezclar el vino de varios recipientes en un vino (nuevo o ya existente) que llena los destinos. */
    COUPAGE,
    /** Añadir un producto enológico a un recipiente (sulfuroso, clarificante…) con una dosis por hectolitro. */
    TRATAMIENTO
}
