package com.molinero.bodega.catalogo.infrastructure.web;

import com.molinero.bodega.catalogo.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/catalogo")
@RequiredArgsConstructor
public class CatalogoController {

    private final CatalogoService catalogoService;

    // --- TipoUva ---
    @GetMapping("/tipos-uva") public Page<CatalogoResponse> findAllTiposUva(Pageable p) { return catalogoService.findAllTiposUva(p); }
    @GetMapping("/tipos-uva/{id}") public CatalogoResponse findTipoUvaById(@PathVariable Long id) { return catalogoService.findTipoUvaById(id); }
    @PostMapping("/tipos-uva") @ResponseStatus(HttpStatus.CREATED) public CatalogoResponse createTipoUva(@Valid @RequestBody CatalogoRequest r) { return catalogoService.createTipoUva(r.nombre()); }
    @PutMapping("/tipos-uva/{id}") public CatalogoResponse updateTipoUva(@PathVariable Long id, @Valid @RequestBody CatalogoRequest r) { return catalogoService.updateTipoUva(id, r.nombre()); }
    @DeleteMapping("/tipos-uva/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteTipoUva(@PathVariable Long id) { catalogoService.deleteTipoUva(id); }

    // --- TipoBarrica ---
    @GetMapping("/tipos-barrica") public Page<CatalogoResponse> findAllTiposBarrica(Pageable p) { return catalogoService.findAllTiposBarrica(p); }
    @GetMapping("/tipos-barrica/{id}") public CatalogoResponse findTipoBarricaById(@PathVariable Long id) { return catalogoService.findTipoBarricaById(id); }
    @PostMapping("/tipos-barrica") @ResponseStatus(HttpStatus.CREATED) public CatalogoResponse createTipoBarrica(@Valid @RequestBody CatalogoRequest r) { return catalogoService.createTipoBarrica(r.nombre()); }
    @PutMapping("/tipos-barrica/{id}") public CatalogoResponse updateTipoBarrica(@PathVariable Long id, @Valid @RequestBody CatalogoRequest r) { return catalogoService.updateTipoBarrica(id, r.nombre()); }
    @DeleteMapping("/tipos-barrica/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteTipoBarrica(@PathVariable Long id) { catalogoService.deleteTipoBarrica(id); }

    // --- TipoCorcho ---
    @GetMapping("/tipos-corcho") public Page<CatalogoResponse> findAllTiposCorcho(Pageable p) { return catalogoService.findAllTiposCorcho(p); }
    @GetMapping("/tipos-corcho/{id}") public CatalogoResponse findTipoCorchoById(@PathVariable Long id) { return catalogoService.findTipoCorchoById(id); }
    @PostMapping("/tipos-corcho") @ResponseStatus(HttpStatus.CREATED) public CatalogoResponse createTipoCorcho(@Valid @RequestBody CatalogoRequest r) { return catalogoService.createTipoCorcho(r.nombre()); }
    @PutMapping("/tipos-corcho/{id}") public CatalogoResponse updateTipoCorcho(@PathVariable Long id, @Valid @RequestBody CatalogoRequest r) { return catalogoService.updateTipoCorcho(id, r.nombre()); }
    @DeleteMapping("/tipos-corcho/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteTipoCorcho(@PathVariable Long id) { catalogoService.deleteTipoCorcho(id); }

    // --- TipoVino ---
    @GetMapping("/tipos-vino") public Page<CatalogoResponse> findAllTiposVino(Pageable p) { return catalogoService.findAllTiposVino(p); }
    @GetMapping("/tipos-vino/{id}") public CatalogoResponse findTipoVinoById(@PathVariable Long id) { return catalogoService.findTipoVinoById(id); }
    @PostMapping("/tipos-vino") @ResponseStatus(HttpStatus.CREATED) public CatalogoResponse createTipoVino(@Valid @RequestBody CatalogoRequest r) { return catalogoService.createTipoVino(r.nombre()); }
    @PutMapping("/tipos-vino/{id}") public CatalogoResponse updateTipoVino(@PathVariable Long id, @Valid @RequestBody CatalogoRequest r) { return catalogoService.updateTipoVino(id, r.nombre()); }
    @DeleteMapping("/tipos-vino/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteTipoVino(@PathVariable Long id) { catalogoService.deleteTipoVino(id); }

    // --- TipoCanula ---
    @GetMapping("/tipos-canula") public Page<CatalogoResponse> findAllTiposCanula(Pageable p) { return catalogoService.findAllTiposCanula(p); }
    @GetMapping("/tipos-canula/{id}") public CatalogoResponse findTipoCanulaById(@PathVariable Long id) { return catalogoService.findTipoCanulaById(id); }
    @PostMapping("/tipos-canula") @ResponseStatus(HttpStatus.CREATED) public CatalogoResponse createTipoCanula(@Valid @RequestBody CatalogoRequest r) { return catalogoService.createTipoCanula(r.nombre()); }
    @PutMapping("/tipos-canula/{id}") public CatalogoResponse updateTipoCanula(@PathVariable Long id, @Valid @RequestBody CatalogoRequest r) { return catalogoService.updateTipoCanula(id, r.nombre()); }
    @DeleteMapping("/tipos-canula/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteTipoCanula(@PathVariable Long id) { catalogoService.deleteTipoCanula(id); }

    // --- TipoEtiqueta ---
    @GetMapping("/tipos-etiqueta") public Page<CatalogoResponse> findAllTiposEtiqueta(Pageable p) { return catalogoService.findAllTiposEtiqueta(p); }
    @GetMapping("/tipos-etiqueta/{id}") public CatalogoResponse findTipoEtiquetaById(@PathVariable Long id) { return catalogoService.findTipoEtiquetaById(id); }
    @PostMapping("/tipos-etiqueta") @ResponseStatus(HttpStatus.CREATED) public CatalogoResponse createTipoEtiqueta(@Valid @RequestBody CatalogoRequest r) { return catalogoService.createTipoEtiqueta(r.nombre()); }
    @PutMapping("/tipos-etiqueta/{id}") public CatalogoResponse updateTipoEtiqueta(@PathVariable Long id, @Valid @RequestBody CatalogoRequest r) { return catalogoService.updateTipoEtiqueta(id, r.nombre()); }
    @DeleteMapping("/tipos-etiqueta/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteTipoEtiqueta(@PathVariable Long id) { catalogoService.deleteTipoEtiqueta(id); }

    // --- TipoProductoEnologico ---
    @GetMapping("/tipos-producto-enologico") public Page<CatalogoResponse> findAllTiposProductoEnologico(Pageable p) { return catalogoService.findAllTiposProductoEnologico(p); }
    @GetMapping("/tipos-producto-enologico/{id}") public CatalogoResponse findTipoProductoEnologicoById(@PathVariable Long id) { return catalogoService.findTipoProductoEnologicoById(id); }
    @PostMapping("/tipos-producto-enologico") @ResponseStatus(HttpStatus.CREATED) public CatalogoResponse createTipoProductoEnologico(@Valid @RequestBody CatalogoRequest r) { return catalogoService.createTipoProductoEnologico(r.nombre()); }
    @PutMapping("/tipos-producto-enologico/{id}") public CatalogoResponse updateTipoProductoEnologico(@PathVariable Long id, @Valid @RequestBody CatalogoRequest r) { return catalogoService.updateTipoProductoEnologico(id, r.nombre()); }
    @DeleteMapping("/tipos-producto-enologico/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteTipoProductoEnologico(@PathVariable Long id) { catalogoService.deleteTipoProductoEnologico(id); }

    // --- TipoMaterialAuxiliar ---
    @GetMapping("/tipos-material-auxiliar") public Page<CatalogoResponse> findAllTiposMaterialAuxiliar(Pageable p) { return catalogoService.findAllTiposMaterialAuxiliar(p); }
    @GetMapping("/tipos-material-auxiliar/{id}") public CatalogoResponse findTipoMaterialAuxiliarById(@PathVariable Long id) { return catalogoService.findTipoMaterialAuxiliarById(id); }
    @PostMapping("/tipos-material-auxiliar") @ResponseStatus(HttpStatus.CREATED) public CatalogoResponse createTipoMaterialAuxiliar(@Valid @RequestBody CatalogoRequest r) { return catalogoService.createTipoMaterialAuxiliar(r.nombre()); }
    @PutMapping("/tipos-material-auxiliar/{id}") public CatalogoResponse updateTipoMaterialAuxiliar(@PathVariable Long id, @Valid @RequestBody CatalogoRequest r) { return catalogoService.updateTipoMaterialAuxiliar(id, r.nombre()); }
    @DeleteMapping("/tipos-material-auxiliar/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteTipoMaterialAuxiliar(@PathVariable Long id) { catalogoService.deleteTipoMaterialAuxiliar(id); }
}
