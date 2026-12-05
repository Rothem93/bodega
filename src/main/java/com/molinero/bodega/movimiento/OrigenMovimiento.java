package com.molinero.bodega.movimiento;

/**
 * Lo que acompaña a un cambio de stock para el historial: el motivo, una referencia (venta, tarea, albarán…) y
 * observaciones libres. Lo pasa quien provoca el cambio al servicio dueño del stock.
 */
public record OrigenMovimiento(MotivoMovimiento motivo, String referencia, String observaciones) {

    public OrigenMovimiento {
        if (motivo == null) throw new IllegalArgumentException("El motivo del movimiento es obligatorio");
    }

    public static OrigenMovimiento de(MotivoMovimiento motivo) {
        return new OrigenMovimiento(motivo, null, null);
    }

    public static OrigenMovimiento de(MotivoMovimiento motivo, String referencia) {
        return new OrigenMovimiento(motivo, referencia, null);
    }
}
