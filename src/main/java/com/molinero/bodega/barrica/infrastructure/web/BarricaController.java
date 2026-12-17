package com.molinero.bodega.barrica.infrastructure.web;

import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaResponse;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.TipoRecipiente;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/barricas")
@RequiredArgsConstructor
public class BarricaController {

    private final BarricaService barricaService;

    @GetMapping
    public Page<BarricaResponse> findAll(Pageable pageable,
                                         @RequestParam(required = false) TipoRecipiente tipoRecipiente) {
        return barricaService.findAll(pageable, tipoRecipiente);
    }

    @GetMapping("/{id}")
    public BarricaResponse findById(@PathVariable Long id) {
        return barricaService.findById(id);
    }

    @GetMapping("/codigo-barras/{codigoBarras}")
    public BarricaResponse findByCodigoBarras(@PathVariable String codigoBarras) {
        return barricaService.findByCodigoBarras(codigoBarras);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BarricaResponse create(@Valid @RequestBody BarricaRequest request) {
        return barricaService.create(request);
    }

    @PutMapping("/{id}")
    public BarricaResponse update(@PathVariable Long id, @Valid @RequestBody BarricaRequest request,
                                  @RequestHeader(value = "If-Match", required = false) Long version) {
        return barricaService.update(id, request, version);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        barricaService.delete(id);
    }

    @GetMapping("/warnings")
    public List<BarricaResponse> findBajoUmbral() {
        return barricaService.findBajoUmbral();
    }
}
