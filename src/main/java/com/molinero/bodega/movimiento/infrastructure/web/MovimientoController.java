package com.molinero.bodega.movimiento.infrastructure.web;

import com.molinero.bodega.movimiento.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.SortDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/movimientos")
@RequiredArgsConstructor
public class MovimientoController {

    private final MovimientoService movimientoService;

    @GetMapping
    public Page<MovimientoResponse> buscar(
            @RequestParam(required = false) TipoStock tipo,
            @RequestParam(required = false) Long entidadId,
            @RequestParam(required = false) MotivoMovimiento motivo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @PageableDefault(size = 20) @SortDefault.SortDefaults({
                    @SortDefault(sort = "fecha", direction = Sort.Direction.DESC),
                    @SortDefault(sort = "id", direction = Sort.Direction.DESC)}) Pageable pageable) {
        return movimientoService.buscar(tipo, entidadId, motivo, desde, hasta, pageable);
    }

    @PostMapping("/entrada")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoResponse entrada(@Valid @RequestBody EntradaStockRequest request) {
        return movimientoService.entrada(request);
    }

    @PostMapping("/ajuste")
    public MovimientoResponse ajuste(@Valid @RequestBody AjusteStockRequest request) {
        return movimientoService.ajuste(request);
    }
}
