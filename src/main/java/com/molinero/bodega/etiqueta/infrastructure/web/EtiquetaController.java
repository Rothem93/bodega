package com.molinero.bodega.etiqueta.infrastructure.web;

import com.molinero.bodega.etiqueta.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/etiquetas") @RequiredArgsConstructor
public class EtiquetaController {
    private final EtiquetaService etiquetaService;
    @GetMapping public Page<EtiquetaResponse> findAll(Pageable p) { return etiquetaService.findAll(p); }
    @GetMapping("/{id}") public EtiquetaResponse findById(@PathVariable Long id) { return etiquetaService.findById(id); }
    @GetMapping("/codigo-barras/{cb}") public EtiquetaResponse findByCodigoBarras(@PathVariable String cb) { return etiquetaService.findByCodigoBarras(cb); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public EtiquetaResponse create(@Valid @RequestBody EtiquetaRequest r) { return etiquetaService.create(r); }
    @PutMapping("/{id}") public EtiquetaResponse update(@PathVariable Long id, @Valid @RequestBody EtiquetaRequest r,
            @RequestHeader(value = "If-Match", required = false) Long version) { return etiquetaService.update(id, r, version); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { etiquetaService.delete(id); }
    @GetMapping("/warnings") public List<EtiquetaResponse> findBajoUmbral() { return etiquetaService.findBajoUmbral(); }
}
