package com.molinero.bodega.uso;

/**
 * Lo implementa cada módulo que guarda ids de entidades de otros módulos (barrica guarda vinoId, tarea guarda
 * barricaId, venta guarda botellaId…). Así el dueño de la entidad comprueba si se usa antes de borrarla sin depender
 * de quien la usa, lo que crearía ciclos entre módulos. Mismo patrón que {@code UsoCatalogo}.
 */
public interface UsoEntidad {

    /** Registros de este módulo que apuntan a {@code id}; 0 si este módulo no guarda ese tipo de entidad. */
    long contarUsos(Referenciable entidad, Long id);

    /** Cómo llamar a esos registros en el mensaje de error, en plural: "barricas", "tareas pendientes". */
    String registros();
}
