package com.molinero.bodega.tarea.infrastructure.web;

import com.molinero.bodega.tarea.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tareas")
@RequiredArgsConstructor
public class TareaController {

    private final TareaService tareaService;

    @GetMapping public Page<TareaResponse> findAll(Pageable p) { return tareaService.findAll(p); }
    @GetMapping("/{id}") public TareaResponse findById(@PathVariable Long id) { return tareaService.findById(id); }
    @GetMapping("/estado/{estado}") public List<TareaResponse> findByEstado(@PathVariable EstadoTarea estado) { return tareaService.findByEstado(estado); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public TareaResponse crear(@Valid @RequestBody TareaRequest request) { return tareaService.crear(request); }
    @PostMapping("/{id}/cancelar") public TareaResponse cancelar(@PathVariable Long id) { return tareaService.cancelar(id); }
    @PostMapping("/{id}/ejecutar") public TareaResponse ejecutarAhora(@PathVariable Long id) { return tareaService.ejecutar(id); }
}
