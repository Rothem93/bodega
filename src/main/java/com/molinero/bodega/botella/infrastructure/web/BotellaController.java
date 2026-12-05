package com.molinero.bodega.botella.infrastructure.web;

import com.molinero.bodega.botella.BotellaRequest;
import com.molinero.bodega.botella.BotellaResponse;
import com.molinero.bodega.botella.BotellaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/botellas")
@RequiredArgsConstructor
public class BotellaController {

    private final BotellaService botellaService;

    @GetMapping
    public Page<BotellaResponse> findAll(Pageable pageable) {
        return botellaService.findAll(pageable);
    }

    @GetMapping("/{id}")
    public BotellaResponse findById(@PathVariable Long id) {
        return botellaService.findById(id);
    }

    @GetMapping("/codigo-barras/{codigoBarras}")
    public BotellaResponse findByCodigoBarras(@PathVariable String codigoBarras) {
        return botellaService.findByCodigoBarras(codigoBarras);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BotellaResponse create(@Valid @RequestBody BotellaRequest request) {
        return botellaService.create(request);
    }

    @PutMapping("/{id}")
    public BotellaResponse update(@PathVariable Long id, @Valid @RequestBody BotellaRequest request,
                                  @RequestHeader(value = "If-Match", required = false) Long version) {
        return botellaService.update(id, request, version);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        botellaService.delete(id);
    }
}
