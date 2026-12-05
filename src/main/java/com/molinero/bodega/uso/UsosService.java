package com.molinero.bodega.uso;

public interface UsosService {

    /**
     * @throws IllegalStateException (409) si algún módulo usa la entidad, con el detalle de quién:
     *                               "No se puede borrar el vino 'Rioja': está en uso (barricas: 1, tareas pendientes: 2)"
     */
    void comprobarSinUsos(Referenciable entidad, Long id, String nombre);
}
