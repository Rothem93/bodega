package com.molinero.bodega.seguridad;

import java.util.List;

public interface UsuarioService {

    List<UsuarioResponse> listar();

    UsuarioResponse buscar(String username);

    /** 409 si el nombre de usuario ya existe (sin distinguir mayúsculas). */
    UsuarioResponse crear(NuevoUsuarioRequest request);

    /**
     * Cambia nombre, rol y estado. 409 si deja la bodega sin ningún administrador activo o si {@code quien} intenta
     * desactivarse o quitarse el rol de administrador a sí mismo.
     */
    UsuarioResponse actualizar(Long id, ActualizarUsuarioRequest request, String quien);

    /** Contraseña nueva puesta por un administrador; los tokens anteriores de ese usuario dejan de valer. */
    void restablecerPassword(Long id, String password);

    /** Cambio de la propia contraseña; 409 si la actual no coincide. Los tokens anteriores dejan de valer. */
    void cambiarPassword(String username, CambioPasswordRequest request);
}
