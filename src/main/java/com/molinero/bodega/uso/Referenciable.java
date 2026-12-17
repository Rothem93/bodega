package com.molinero.bodega.uso;

/** Entidades que otros módulos guardan por id y que no se pueden borrar mientras se usen. */
public enum Referenciable {
    VINO("el vino"),
    BARRICA("la barrica"),
    CORCHO("el corcho"),
    CANULA("la cánula"),
    ETIQUETA("la etiqueta"),
    BOTELLA("la botella"),
    LOTE("el lote"),
    PRODUCTO_ENOLOGICO("el producto enológico");

    private final String articulo;

    Referenciable(String articulo) {
        this.articulo = articulo;
    }

    /** Nombre con artículo para los mensajes: "el vino", "la barrica"… */
    public String articulo() {
        return articulo;
    }
}
