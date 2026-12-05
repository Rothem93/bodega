package com.molinero.bodega.seguridad;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Contraseña nueva que pone un administrador a otro usuario. */
public record PasswordRequest(
        @NotBlank @Size(min = 8, max = 100, message = "debe tener entre 8 y 100 caracteres") String password
) {
}
