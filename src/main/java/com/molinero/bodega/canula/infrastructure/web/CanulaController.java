package com.molinero.bodega.canula.infrastructure.web;

import com.molinero.bodega.canula.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/canulas") @RequiredArgsConstructor
public class CanulaController {
    private final CanulaService canulaService;
    @GetMapping public Page<CanulaResponse> findAll(Pageable p) { return canulaService.findAll(p); }
    @GetMapping("/{id}") public CanulaResponse findById(@PathVariable Long id) { return canulaService.findById(id); }
    @GetMapping("/codigo-barras/{cb}") public CanulaResponse findByCodigoBarras(@PathVariable String cb) { return canulaService.findByCodigoBarras(cb); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public CanulaResponse create(@Valid @RequestBody CanulaRequest r) { return canulaService.create(r); }
    @PutMapping("/{id}") public CanulaResponse update(@PathVariable Long id, @Valid @RequestBody CanulaRequest r,
            @RequestHeader(value = "If-Match", required = false) Long version) { return canulaService.update(id, r, version); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { canulaService.delete(id); }
    @GetMapping("/warnings") public List<CanulaResponse> findBajoUmbral() { return canulaService.findBajoUmbral(); }
}
