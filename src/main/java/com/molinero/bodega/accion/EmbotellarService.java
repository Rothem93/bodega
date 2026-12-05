package com.molinero.bodega.accion;

import com.molinero.bodega.botella.BotellaResponse;

public interface EmbotellarService {
    BotellaResponse embotellar(EmbotellarRequest request);
    OpcionesEmbotelladoResponse calcularOpciones(Long vinoId);
}
