package com.molinero.bodega.material_auxiliar.infrastructure.web;

import com.molinero.bodega.material_auxiliar.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController @RequestMapping("/api/materiales-auxiliares") @RequiredArgsConstructor
public class MaterialAuxiliarController {
    private final MaterialAuxiliarService service;

    @GetMapping public Page<MaterialAuxiliarResponse> findAll(Pageable pageable) { return service.findAll(pageable); }
    @GetMapping("/{id}") public MaterialAuxiliarResponse findById(@PathVariable Long id) { return service.findById(id); }
    @GetMapping("/codigo-barras/{cb}") public MaterialAuxiliarResponse findByCodigoBarras(@PathVariable String cb) { return service.findByCodigoBarras(cb); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public MaterialAuxiliarResponse create(@Valid @RequestBody MaterialAuxiliarRequest r) { return service.create(r); }
    @PutMapping("/{id}") public MaterialAuxiliarResponse update(@PathVariable Long id, @Valid @RequestBody MaterialAuxiliarRequest r,
            @RequestHeader(value = "If-Match", required = false) Long version) { return service.update(id, r, version); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { service.delete(id); }
    @GetMapping("/warnings") public List<MaterialAuxiliarResponse> findBajoUmbral() { return service.findBajoUmbral(); }
}
