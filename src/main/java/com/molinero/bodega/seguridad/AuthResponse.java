package com.molinero.bodega.seguridad;

/** Token y quién ha entrado, para que el frontend sepa qué mostrar según el rol. */
public record AuthResponse(String token, String username, String nombre, Rol rol) {
}
