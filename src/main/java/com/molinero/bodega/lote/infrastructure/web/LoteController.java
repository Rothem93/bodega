package com.molinero.bodega.lote.infrastructure.web;

import com.molinero.bodega.lote.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/lotes") @RequiredArgsConstructor
public class LoteController {
    private final LoteService loteService;
    @GetMapping public Page<LoteResponse> findAll(Pageable p) { return loteService.findAll(p); }
    @GetMapping("/{id}") public LoteResponse findById(@PathVariable Long id) { return loteService.findById(id); }
    @GetMapping("/codigo/{codigo}") public LoteResponse findByCodigo(@PathVariable String codigo) { return loteService.findByCodigo(codigo); }
    @GetMapping("/codigo-barras/{cb}") public LoteResponse findByCodigoBarras(@PathVariable String cb) { return loteService.findByCodigoBarras(cb); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public LoteResponse create(@Valid @RequestBody LoteRequest r) { return loteService.create(r); }
    @PutMapping("/{id}") public LoteResponse update(@PathVariable Long id, @Valid @RequestBody LoteRequest r) { return loteService.update(id, r); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { loteService.delete(id); }
}
