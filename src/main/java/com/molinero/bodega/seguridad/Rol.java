package com.molinero.bodega.seguridad;

/**
 * ADMIN lo puede todo. OPERARIO recibe materiales (entradas, alta de fichas nuevas y asociar el código de un paquete) y
 * consulta el resto; no edita ni borra nada: los errores los corrige un administrador.
 */
public enum Rol {
    ADMIN,
    OPERARIO
}
