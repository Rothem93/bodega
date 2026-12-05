package com.molinero.bodega.accion;

import com.molinero.bodega.botella.BotellaResponse;

public interface EmbotellarService {
    BotellaResponse embotellar(EmbotellarRequest request);
    OpcionesEmbotelladoResponse calcularOpciones(Long vinoId);

    /**
     * Comprueba que el corcho, la cánula y las etiquetas existen (404 si no) y que cada etiqueta va en su posición
     * (409 si no). No mira el stock, que puede cambiar antes de que se ejecute una tarea programada.
     */
    void comprobarMateriales(Long corchoId, Long canulaId, Long etiquetaDelanteraId, Long etiquetaTraseraId);
}
