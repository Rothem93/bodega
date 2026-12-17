package com.molinero.bodega.analisis.infrastructure.web;

import com.molinero.bodega.analisis.AnalisisRequest;
import com.molinero.bodega.analisis.AnalisisResponse;
import com.molinero.bodega.analisis.AnalisisService;
import com.molinero.bodega.analisis.RangoAnalisisRequest;
import com.molinero.bodega.analisis.RangoAnalisisResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/analisis")
@RequiredArgsConstructor
public class AnalisisController {

    private final AnalisisService analisisService;

    @GetMapping
    public Page<AnalisisResponse> buscar(@RequestParam(required = false) Long barricaId,
                                         @RequestParam(required = false) Long vinoId,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                         Pageable pageable) {
        return analisisService.buscar(barricaId, vinoId, desde, hasta, pageable);
    }

    @GetMapping("/{id}")
    public AnalisisResponse findById(@PathVariable Long id) {
        return analisisService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AnalisisResponse crear(@Valid @RequestBody AnalisisRequest request) {
        return analisisService.crear(request);
    }

    @PutMapping("/{id}")
    public AnalisisResponse actualizar(@PathVariable Long id, @Valid @RequestBody AnalisisRequest request) {
        return analisisService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Long id) {
        analisisService.borrar(id);
    }

    @GetMapping("/rangos")
    public List<RangoAnalisisResponse> rangos() {
        return analisisService.rangos();
    }

    @PostMapping("/rangos")
    @ResponseStatus(HttpStatus.CREATED)
    public RangoAnalisisResponse crearRango(@Valid @RequestBody RangoAnalisisRequest request) {
        return analisisService.crearRango(request);
    }

    @PutMapping("/rangos/{id}")
    public RangoAnalisisResponse actualizarRango(@PathVariable Long id, @Valid @RequestBody RangoAnalisisRequest request) {
        return analisisService.actualizarRango(id, request);
    }

    @DeleteMapping("/rangos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrarRango(@PathVariable Long id) {
        analisisService.borrarRango(id);
    }
}
