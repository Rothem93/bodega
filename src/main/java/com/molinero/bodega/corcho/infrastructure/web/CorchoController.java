package com.molinero.bodega.corcho.infrastructure.web;

import com.molinero.bodega.corcho.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/corchos") @RequiredArgsConstructor
public class CorchoController {
    private final CorchoService corchoService;

    @GetMapping public Page<CorchoResponse> findAll(Pageable pageable) { return corchoService.findAll(pageable); }
    @GetMapping("/{id}") public CorchoResponse findById(@PathVariable Long id) { return corchoService.findById(id); }
    @GetMapping("/codigo-barras/{cb}") public CorchoResponse findByCodigoBarras(@PathVariable String cb) { return corchoService.findByCodigoBarras(cb); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public CorchoResponse create(@Valid @RequestBody CorchoRequest r) { return corchoService.create(r); }
    @PutMapping("/{id}") public CorchoResponse update(@PathVariable Long id, @Valid @RequestBody CorchoRequest r,
            @RequestHeader(value = "If-Match", required = false) Long version) { return corchoService.update(id, r, version); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { corchoService.delete(id); }
    @GetMapping("/warnings") public List<CorchoResponse> findBajoUmbral() { return corchoService.findBajoUmbral(); }
}
