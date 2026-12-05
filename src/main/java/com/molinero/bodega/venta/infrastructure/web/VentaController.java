package com.molinero.bodega.venta.infrastructure.web;

import com.molinero.bodega.venta.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/ventas")
@RequiredArgsConstructor
public class VentaController {

    private final VentaService ventaService;

    /** Filtros opcionales: {@code ?desde=2026-12-01&hasta=2026-12-31&botellaId=3} (días incluidos). */
    @GetMapping
    public Page<VentaResponse> buscar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                      @RequestParam(required = false) Long botellaId,
                                      @PageableDefault(size = 20, sort = "fecha", direction = Sort.Direction.DESC) Pageable p) {
        return ventaService.buscar(desde, hasta, botellaId, p);
    }

    /** Unidades e importe por mes y vino; sin fechas, de todas las ventas. */
    @GetMapping("/resumen")
    public VentaResumenResponse resumen(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ventaService.resumen(desde, hasta);
    }
    @GetMapping("/{id}") public VentaResponse findById(@PathVariable Long id) { return ventaService.findById(id); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public VentaResponse create(@Valid @RequestBody VentaRequest r) { return ventaService.create(r); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { ventaService.delete(id); }
}
