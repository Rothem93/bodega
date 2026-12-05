package com.molinero.bodega.catalogo.infrastructure.web;

import com.molinero.bodega.catalogo.CatalogoInfo;
import com.molinero.bodega.catalogo.CatalogoRequest;
import com.molinero.bodega.catalogo.CatalogoResponse;
import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

/**
 * Un único conjunto de endpoints para todos los catálogos: {@code /api/catalogo/{catalogo}} con
 * {@code catalogo} = tipos-uva, tipos-vino, tipos-barrica… (ver {@link TipoCatalogo}). Una ruta desconocida da 404.
 */
@RestController
@RequestMapping("/api/catalogo")
@RequiredArgsConstructor
public class CatalogoController {

    private final CatalogoService catalogoService;

    @GetMapping
    public List<CatalogoInfo> catalogos() {
        return Arrays.stream(TipoCatalogo.values()).map(CatalogoInfo::from).toList();
    }

    @GetMapping("/{catalogo}")
    public Page<CatalogoResponse> findAll(@PathVariable String catalogo,
                                          @PageableDefault(size = 20, sort = "nombre") Pageable pageable) {
        return catalogoService.findAll(TipoCatalogo.desdeRuta(catalogo), pageable);
    }

    @GetMapping("/{catalogo}/{id}")
    public CatalogoResponse findById(@PathVariable String catalogo, @PathVariable Long id) {
        return catalogoService.findById(TipoCatalogo.desdeRuta(catalogo), id);
    }

    @PostMapping("/{catalogo}")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogoResponse create(@PathVariable String catalogo, @Valid @RequestBody CatalogoRequest request) {
        return catalogoService.create(TipoCatalogo.desdeRuta(catalogo), request.nombre());
    }

    @PutMapping("/{catalogo}/{id}")
    public CatalogoResponse update(@PathVariable String catalogo, @PathVariable Long id,
                                   @Valid @RequestBody CatalogoRequest request) {
        return catalogoService.update(TipoCatalogo.desdeRuta(catalogo), id, request.nombre());
    }

    @DeleteMapping("/{catalogo}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String catalogo, @PathVariable Long id) {
        catalogoService.delete(TipoCatalogo.desdeRuta(catalogo), id);
    }
}
