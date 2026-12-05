package com.molinero.bodega.catalogo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Operaciones iguales para todos los catálogos de tipos; el catálogo se elige con {@link TipoCatalogo}. */
public interface CatalogoService {

    Page<CatalogoResponse> findAll(TipoCatalogo catalogo, Pageable pageable);

    CatalogoResponse findById(TipoCatalogo catalogo, Long id);

    /**
     * Para los módulos que guardan un id de tipo: no hace nada con id nulo (campo opcional).
     *
     * @throws jakarta.persistence.EntityNotFoundException (404) si el tipo no existe en ese catálogo
     */
    default void comprobarExiste(TipoCatalogo catalogo, Long id) {
        if (id != null) {
            findById(catalogo, id);
        }
    }

    CatalogoResponse create(TipoCatalogo catalogo, String nombre);

    CatalogoResponse update(TipoCatalogo catalogo, Long id, String nombre);

    /** @throws IllegalStateException (409) si algún registro usa el tipo */
    void delete(TipoCatalogo catalogo, Long id);
}
