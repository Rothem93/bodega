package com.molinero.bodega;

/**
 * La ficha cambió desde que se abrió el formulario: la versión que envía el cliente (cabecera If-Match) no es la
 * actual. {@code GlobalExceptionHandler} la traduce a 409.
 */
public class VersionDesfasadaException extends RuntimeException {

    public VersionDesfasadaException(String entidad) {
        super("%s ha cambiado desde que abriste la ficha (otra persona u operación la modificó). Vuelve a abrirla para ver los datos actuales."
                .formatted(entidad));
    }

    /** No hace nada si el cliente no envía versión. */
    public static void comprobar(Long esperada, Long actual, String entidad) {
        if (esperada != null && !esperada.equals(actual)) throw new VersionDesfasadaException(entidad);
    }
}
