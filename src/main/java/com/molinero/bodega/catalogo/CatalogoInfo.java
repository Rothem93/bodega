package com.molinero.bodega.catalogo;

/** Un catálogo disponible, para que el frontend pinte sus pestañas sin tener la lista fija. */
public record CatalogoInfo(String ruta, String nombre) {

    public static CatalogoInfo from(TipoCatalogo tipo) {
        return new CatalogoInfo(tipo.ruta(), tipo.nombre());
    }
}
