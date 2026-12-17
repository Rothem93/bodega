package com.molinero.bodega.analisis;

/** Parámetros que se miden en un análisis, con su nombre y unidad para mostrarlos. */
public enum ParametroAnalisis {
    PH("pH", ""),
    ACIDEZ_TOTAL("Acidez total", "g/L tartárico"),
    ACIDEZ_VOLATIL("Acidez volátil", "g/L acético"),
    SO2_LIBRE("SO₂ libre", "mg/L"),
    SO2_TOTAL("SO₂ total", "mg/L"),
    GRADO("Grado alcohólico", "% vol"),
    DENSIDAD("Densidad", "g/mL"),
    TEMPERATURA("Temperatura", "°C"),
    AZUCARES_REDUCTORES("Azúcares reductores", "g/L"),
    ACIDO_MALICO("Ácido málico", "g/L");

    private final String nombre;
    private final String unidad;

    ParametroAnalisis(String nombre, String unidad) {
        this.nombre = nombre;
        this.unidad = unidad;
    }

    public String nombre() { return nombre; }

    public String unidad() { return unidad; }
}
