package com.molinero.bodega.codigobarras;

/** Entidades que pueden llevar código de barras. En minúsculas es el {@code tipo} que devuelve el escaneo. */
public enum TipoCodigo {
    BARRICA("BAR-"),
    BOTELLA("BOT-"),
    CORCHO("COR-"),
    CANULA("CAN-"),
    ETIQUETA("ETI-"),
    LOTE("LOT-"),
    MATERIAL_AUXILIAR("MAT-"),
    PRODUCTO_ENOLOGICO("PEN-"),
    VINO("VIN-");

    private final String prefijo;

    TipoCodigo(String prefijo) {
        this.prefijo = prefijo;
    }

    /** Prefijo de los códigos que genera la aplicación para este tipo ({@code BAR-000012}). */
    public String prefijo() {
        return prefijo;
    }
}
