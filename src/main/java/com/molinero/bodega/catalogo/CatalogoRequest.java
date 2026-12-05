package com.molinero.bodega.catalogo;

import jakarta.validation.constraints.NotBlank;

public record CatalogoRequest(@NotBlank String nombre) {
}
