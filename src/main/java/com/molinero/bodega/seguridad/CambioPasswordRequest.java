package com.molinero.bodega.seguridad;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cambio de la propia contraseña: exige la actual. */
public record CambioPasswordRequest(
        @NotBlank String actual,
        @NotBlank @Size(min = 8, max = 100, message = "debe tener entre 8 y 100 caracteres") String nueva
) {
}
