package com.molinero.bodega.operacion.infrastructure.web;

import com.molinero.bodega.operacion.CoupageRequest;
import com.molinero.bodega.operacion.MermaRequest;
import com.molinero.bodega.operacion.OperacionResponse;
import com.molinero.bodega.operacion.OperacionService;
import com.molinero.bodega.operacion.RellenoRequest;
import com.molinero.bodega.operacion.TrasiegoRequest;
import com.molinero.bodega.operacion.TratamientoRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/operaciones")
@RequiredArgsConstructor
public class OperacionController {

    private final OperacionService operacionService;

    @GetMapping
    public Page<OperacionResponse> buscar(@RequestParam(required = false) Long barricaId, Pageable pageable) {
        return operacionService.buscar(barricaId, pageable);
    }

    @PostMapping("/trasiego")
    @ResponseStatus(HttpStatus.CREATED)
    public OperacionResponse trasegar(@Valid @RequestBody TrasiegoRequest request) {
        return operacionService.trasegar(request, null);
    }

    @PostMapping("/relleno")
    @ResponseStatus(HttpStatus.CREATED)
    public OperacionResponse rellenar(@Valid @RequestBody RellenoRequest request) {
        return operacionService.rellenar(request);
    }

    @PostMapping("/coupage")
    @ResponseStatus(HttpStatus.CREATED)
    public OperacionResponse coupage(@Valid @RequestBody CoupageRequest request) {
        return operacionService.coupage(request);
    }

    @PostMapping("/tratamiento")
    @ResponseStatus(HttpStatus.CREATED)
    public List<OperacionResponse> tratar(@Valid @RequestBody TratamientoRequest request) {
        return operacionService.tratar(request);
    }

    @PostMapping("/merma")
    @ResponseStatus(HttpStatus.CREATED)
    public OperacionResponse registrarMerma(@Valid @RequestBody MermaRequest request) {
        return operacionService.registrarMerma(request);
    }
}
