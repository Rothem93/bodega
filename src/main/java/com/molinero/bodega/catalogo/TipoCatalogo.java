package com.molinero.bodega.catalogo;

import jakarta.persistence.EntityNotFoundException;

import java.util.Arrays;

/** Catálogos de tipos. {@code ruta} es el segmento de URL: {@code /api/catalogo/tipos-uva}. */
public enum TipoCatalogo {
    UVA("tipos-uva", "Tipos de uva"),
    VINO("tipos-vino", "Tipos de vino"),
    BARRICA("tipos-barrica", "Tipos de barrica"),
    CORCHO("tipos-corcho", "Tipos de corcho"),
    CANULA("tipos-canula", "Tipos de cánula"),
    ETIQUETA("tipos-etiqueta", "Tipos de etiqueta"),
    PRODUCTO_ENOLOGICO("tipos-producto-enologico", "Tipos de producto enológico"),
    MATERIAL_AUXILIAR("tipos-material-auxiliar", "Tipos de material auxiliar");

    private final String ruta;
    private final String nombre;

    TipoCatalogo(String ruta, String nombre) {
        this.ruta = ruta;
        this.nombre = nombre;
    }

    public String ruta() {
        return ruta;
    }

    public String nombre() {
        return nombre;
    }

    /** @throws EntityNotFoundException (404) si la ruta no es de ningún catálogo */
    public static TipoCatalogo desdeRuta(String ruta) {
        return Arrays.stream(values())
                .filter(t -> t.ruta.equals(ruta))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Catálogo no encontrado: " + ruta));
    }
}
