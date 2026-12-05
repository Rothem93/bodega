package com.molinero.bodega.movimiento;

/** Entidades con stock cuyo historial de movimientos se guarda. */
public enum TipoStock {
    BARRICA("barrica", "litros", false),
    BOTELLA("botella", "botellas", true),
    CORCHO("corcho", "unidades", true),
    CANULA("cánula", "unidades", true),
    ETIQUETA("etiqueta", "unidades", true),
    PRODUCTO_ENOLOGICO("producto enológico", "unidades", true),
    MATERIAL_AUXILIAR("material auxiliar", "unidades", true);

    private final String descripcion;
    private final String unidad;
    private final boolean unidadesEnteras;

    TipoStock(String descripcion, String unidad, boolean unidadesEnteras) {
        this.descripcion = descripcion;
        this.unidad = unidad;
        this.unidadesEnteras = unidadesEnteras;
    }

    public String descripcion() { return descripcion; }

    public String unidad() { return unidad; }

    /** Todo menos la barrica se cuenta en unidades enteras; la barrica, en litros con decimales. */
    public boolean unidadesEnteras() { return unidadesEnteras; }
}
