package com.molinero.bodega.producto_enologico;

import java.math.BigDecimal;

/**
 * Unidad en la que se cuenta el stock de un producto enológico. Las dosis de un tratamiento van en la unidad base
 * ({@link #base()}) por hectolitro: g/hL para los productos en g o kg, ml/hL para ml o l, unidades/hL para unidades.
 */
public enum UnidadProducto {
    UNIDAD("ud", "ud", BigDecimal.ONE),
    GRAMO("g", "g", BigDecimal.ONE),
    KILOGRAMO("kg", "g", BigDecimal.valueOf(1000)),
    MILILITRO("ml", "ml", BigDecimal.ONE),
    LITRO("l", "ml", BigDecimal.valueOf(1000));

    private final String simbolo;
    private final String base;
    private final BigDecimal factor;

    UnidadProducto(String simbolo, String base, BigDecimal factor) {
        this.simbolo = simbolo;
        this.base = base;
        this.factor = factor;
    }

    public String simbolo() { return simbolo; }

    /** Símbolo de la unidad en que se dan las dosis (por hL). */
    public String base() { return base; }

    /** Cuántas unidades base hay en una de esta unidad (1000 g en un kg). */
    public BigDecimal factor() { return factor; }
}
