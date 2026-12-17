package com.molinero.bodega.barrica;

/**
 * Clase de recipiente del módulo {@code barrica}: todos se llenan, se vacían, se trasiegan y se embotellan igual.
 * El tipo de barrica del catálogo (roble francés, americano…) solo vale para {@link #BARRICA}.
 */
public enum TipoRecipiente {
    BARRICA, DEPOSITO, TINA;

    /** Nombre para los mensajes y las pegatinas. */
    public String texto() {
        return switch (this) {
            case BARRICA -> "Barrica";
            case DEPOSITO -> "Depósito";
            case TINA -> "Tina";
        };
    }
}
