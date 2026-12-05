package com.molinero.bodega.catalogo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Operaciones iguales para todos los catálogos de tipos; el catálogo se elige con {@link TipoCatalogo}. */
public interface CatalogoService {

    Page<CatalogoResponse> findAll(TipoCatalogo catalogo, Pageable pageable);

    CatalogoResponse findById(TipoCatalogo catalogo, Long id);

    CatalogoResponse create(TipoCatalogo catalogo, String nombre);

    CatalogoResponse update(TipoCatalogo catalogo, Long id, String nombre);

    /** @throws IllegalStateException (409) si algún registro usa el tipo */
    void delete(TipoCatalogo catalogo, Long id);
}
