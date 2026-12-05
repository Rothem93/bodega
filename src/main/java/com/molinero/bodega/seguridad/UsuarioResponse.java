package com.molinero.bodega.seguridad;

import com.molinero.bodega.seguridad.domain.Usuario;

import java.time.LocalDateTime;

public record UsuarioResponse(Long id, String username, String nombre, Rol rol, boolean activo, LocalDateTime fechaAlta) {

    public static UsuarioResponse from(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getUsername(), u.getNombre(), u.getRol(), u.isActivo(), u.getFechaAlta());
    }
}
