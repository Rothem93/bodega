package com.molinero.bodega.accion;

import com.molinero.bodega.canula.CanulaResponse;
import com.molinero.bodega.corcho.CorchoResponse;
import com.molinero.bodega.etiqueta.EtiquetaResponse;
import com.molinero.bodega.vino.VinoResponse;

import java.util.List;

/**
 * @param barricas barricas que contienen ahora el vino y tienen litros; vacía si no se puede embotellar
 */
public record OpcionesEmbotelladoResponse(
        VinoResponse vino,
        List<OpcionBarrica> barricas,
        List<CorchoResponse> corchos,
        List<CanulaResponse> canulas,
        List<EtiquetaResponse> etiquetasDelanteras,
        List<EtiquetaResponse> etiquetasTraseras
) {
}
