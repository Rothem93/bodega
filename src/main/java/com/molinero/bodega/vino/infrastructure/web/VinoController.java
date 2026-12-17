package com.molinero.bodega.vino.infrastructure.web;

import com.molinero.bodega.vino.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/vinos") @RequiredArgsConstructor
public class VinoController {
    private final VinoService vinoService;
    @GetMapping public Page<VinoResponse> findAll(Pageable p) { return vinoService.findAll(p); }
    @GetMapping("/{id}") public VinoResponse findById(@PathVariable Long id) { return vinoService.findById(id); }
    @GetMapping("/codigo-barras/{cb}") public VinoResponse findByCodigoBarras(@PathVariable String cb) { return vinoService.findByCodigoBarras(cb); }
    @GetMapping("/{id}/composicion") public List<ComponenteVino> composicion(@PathVariable Long id) { return vinoService.composicion(id); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public VinoResponse create(@Valid @RequestBody VinoRequest r) { return vinoService.create(r); }
    @PutMapping("/{id}") public VinoResponse update(@PathVariable Long id, @Valid @RequestBody VinoRequest r) { return vinoService.update(id, r); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { vinoService.delete(id); }
}
