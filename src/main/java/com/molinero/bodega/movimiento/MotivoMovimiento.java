package com.molinero.bodega.movimiento;

/** Por qué cambió el stock. */
public enum MotivoMovimiento {
    /** Stock que había al crear el historial (migración V4). */
    SALDO_INICIAL,
    /** Cantidad con la que se dio de alta la ficha. */
    ALTA,
    /** Cantidad cambiada a mano en la ficha. */
    EDICION,
    /** Entrada de mercancía (compra, recepción, devolución). */
    ENTRADA,
    /** Recuento de inventario: la cantidad se fija a lo contado. */
    AJUSTE,
    EMBOTELLADO,
    VENTA,
    /** Venta borrada: las botellas vuelven al stock. */
    VENTA_ANULADA,
    LLENADO,
    VACIADO,
    LIMPIEZA,
    /** Vino que sale de un recipiente o entra en otro al trasegar (operación de bodega). */
    TRASIEGO,
    /** Vino perdido: evaporación, posos de un trasiego. */
    MERMA,
    /** Vino que sale de un recipiente para completar otros del mismo vino, o que entra en ellos. */
    RELLENO,
    /** Vino que sale de un recipiente hacia una mezcla, o la mezcla que entra en su destino. */
    COUPAGE,
    /** Producto enológico gastado en el tratamiento de un recipiente. */
    TRATAMIENTO
}
