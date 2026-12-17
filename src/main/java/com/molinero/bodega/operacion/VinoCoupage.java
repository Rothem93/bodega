package com.molinero.bodega.operacion;

import jakarta.validation.constraints.Size;

/**
 * Vino que resulta de un coupage: uno que ya existe ({@code id}) o uno nuevo ({@code nombre} y los tipos). Hay que
 * indicar uno de los dos, no ambos.
 */
public record VinoCoupage(
        Long id,
        @Size(max = 255) String nombre,
        @Size(max = 500) String descripcion,
        Long tipoUvaId,
        Long tipoVinoId
) {
}
