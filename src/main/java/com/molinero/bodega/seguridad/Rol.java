package com.molinero.bodega.seguridad;

/**
 * ADMIN lo puede todo. OPERARIO hace el trabajo diario: consulta, escanea, embotella, vende, da entradas y ajustes de
 * stock y crea, ejecuta o cancela tareas; no edita fichas ni catálogo, no borra y no gestiona usuarios.
 */
public enum Rol {
    ADMIN,
    OPERARIO
}
