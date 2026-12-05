package com.molinero.bodega.seguridad;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ActualizarUsuarioRequest(@Size(max = 100) String nombre, @NotNull Rol rol, @NotNull Boolean activo) {
}
