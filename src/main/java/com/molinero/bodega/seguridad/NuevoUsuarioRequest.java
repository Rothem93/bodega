package com.molinero.bodega.seguridad;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record NuevoUsuarioRequest(
        @NotBlank @Size(min = 3, max = 50)
        @Pattern(regexp = "[A-Za-z0-9._-]+", message = "solo letras sin tildes, números, punto, guion y guion bajo")
        String username,
        @Size(max = 100) String nombre,
        @NotNull Rol rol,
        @NotBlank @Size(min = 8, max = 100, message = "debe tener entre 8 y 100 caracteres") String password
) {
}
