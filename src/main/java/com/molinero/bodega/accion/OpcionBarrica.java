package com.molinero.bodega.accion;

import com.molinero.bodega.barrica.BarricaResponse;

import java.util.List;

/** Una barrica con el vino y las botellas que se pueden llenar con sus litros, por tamaño. */
public record OpcionBarrica(
        BarricaResponse barrica,
        List<OpcionTamano> tamanos
) {
}
