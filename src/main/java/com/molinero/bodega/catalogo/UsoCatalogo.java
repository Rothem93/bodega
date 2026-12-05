package com.molinero.bodega.catalogo;

/**
 * La implementa cada módulo que guarda ids de tipos del catálogo, para que el catálogo pueda negarse a borrar un tipo
 * en uso sin depender de esos módulos (la dependencia va del módulo al catálogo, no al revés).
 */
public interface UsoCatalogo {

    /** Cuántos registros del módulo usan ese tipo; 0 si el módulo no usa ese catálogo. */
    long contarUsos(TipoCatalogo catalogo, Long tipoId);

    /** Qué se cuenta, en plural, para el mensaje de error: "barricas", "botellas"… */
    String registros();
}
