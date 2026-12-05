package com.molinero.bodega.venta.infrastructure.web;

import com.molinero.bodega.venta.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ventas")
@RequiredArgsConstructor
public class VentaController {

    private final VentaService ventaService;

    @GetMapping public Page<VentaResponse> findAll(Pageable p) { return ventaService.findAll(p); }
    @GetMapping("/{id}") public VentaResponse findById(@PathVariable Long id) { return ventaService.findById(id); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public VentaResponse create(@Valid @RequestBody VentaRequest r) { return ventaService.create(r); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { ventaService.delete(id); }
}
