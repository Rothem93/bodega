package com.molinero.bodega.movimiento;

/** Entidades con stock cuyo historial de movimientos se guarda. */
public enum TipoStock {
    BARRICA("barrica", "litros", false),
    BOTELLA("botella", "botellas", true),
    CORCHO("corcho", "unidades", true),
    CANULA("cánula", "unidades", true),
    ETIQUETA("etiqueta", "unidades", true),
    PRODUCTO_ENOLOGICO("producto enológico", "unidades de su ficha", false),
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

    /** La barrica (litros) y el producto enológico (g, kg, ml, l…) admiten decimales; el resto, unidades enteras. */
    public boolean unidadesEnteras() { return unidadesEnteras; }

    /** Material que se recibe por paquetes; no lo son el vino en recipientes ni las botellas. */
    public boolean esMaterial() { return this != BARRICA && this != BOTELLA; }
}
