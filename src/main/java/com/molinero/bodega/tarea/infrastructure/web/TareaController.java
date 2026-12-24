package com.molinero.bodega.tarea.infrastructure.web;

import com.molinero.bodega.tarea.*;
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
import java.util.List;

@RestController
@RequestMapping("/api/tareas")
@RequiredArgsConstructor
public class TareaController {

    private final TareaService tareaService;

    /** Filtros opcionales: {@code ?estado=ERROR&tipo=LLENADO&desde=2026-12-01&hasta=2026-12-31} (días incluidos). */
    @GetMapping
    public Page<TareaResponse> buscar(@RequestParam(required = false) EstadoTarea estado,
                                      @RequestParam(required = false) TipoTarea tipo,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                      @PageableDefault(size = 20, sort = "fechaProgramada", direction = Sort.Direction.DESC) Pageable p) {
        return tareaService.buscar(estado, tipo, desde, hasta, p);
    }
    @GetMapping("/{id}") public TareaResponse findById(@PathVariable Long id) { return tareaService.findById(id); }
    @GetMapping("/estado/{estado}") public List<TareaResponse> findByEstado(@PathVariable EstadoTarea estado) { return tareaService.findByEstado(estado); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public TareaResponse crear(@Valid @RequestBody TareaRequest request) { return tareaService.crear(request); }
    @PutMapping("/{id}") public TareaResponse actualizar(@PathVariable Long id, @Valid @RequestBody TareaRequest request) { return tareaService.actualizar(id, request); }
    @PostMapping("/{id}/cancelar") public TareaResponse cancelar(@PathVariable Long id) { return tareaService.cancelar(id); }
    @PostMapping("/{id}/ejecutar") public TareaResponse ejecutarAhora(@PathVariable Long id) { return tareaService.ejecutar(id); }
    @GetMapping("/recurrentes") public List<RecurrenciaResponse> recurrentes() { return tareaService.recurrentes(); }
    @PostMapping("/recurrentes") @ResponseStatus(HttpStatus.CREATED) public RecurrenciaResponse crearRecurrente(@Valid @RequestBody RecurrenciaRequest request) { return tareaService.crearRecurrente(request); }
    @PostMapping("/recurrentes/{id}/activar") public RecurrenciaResponse activar(@PathVariable Long id) { return tareaService.activarRecurrente(id, true); }
    @PostMapping("/recurrentes/{id}/desactivar") public RecurrenciaResponse desactivar(@PathVariable Long id) { return tareaService.activarRecurrente(id, false); }
}
