package com.molinero.bodega.producto_enologico.infrastructure.web;

import com.molinero.bodega.producto_enologico.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController @RequestMapping("/api/productos-enologicos") @RequiredArgsConstructor
public class ProductoEnologicoController {
    private final ProductoEnologicoService service;

    @GetMapping public Page<ProductoEnologicoResponse> findAll(Pageable pageable) { return service.findAll(pageable); }
    @GetMapping("/{id}") public ProductoEnologicoResponse findById(@PathVariable Long id) { return service.findById(id); }
    @GetMapping("/codigo-barras/{cb}") public ProductoEnologicoResponse findByCodigoBarras(@PathVariable String cb) { return service.findByCodigoBarras(cb); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public ProductoEnologicoResponse create(@Valid @RequestBody ProductoEnologicoRequest r) { return service.create(r); }
    @PutMapping("/{id}") public ProductoEnologicoResponse update(@PathVariable Long id, @Valid @RequestBody ProductoEnologicoRequest r,
            @RequestHeader(value = "If-Match", required = false) Long version) { return service.update(id, r, version); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { service.delete(id); }
    @GetMapping("/warnings") public List<ProductoEnologicoResponse> findBajoUmbral() { return service.findBajoUmbral(); }
    @GetMapping("/caducados") public List<ProductoEnologicoResponse> findCaducados() { return service.findCaducados(); }
    @GetMapping("/proximos-a-caducar") public List<ProductoEnologicoResponse> findProximosACaducar(@RequestParam(defaultValue = "30") int dias) { return service.findProximosACaducar(dias); }
}
