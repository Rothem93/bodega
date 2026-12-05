package com.molinero.bodega.accion.infrastructure.web;

import com.molinero.bodega.accion.EmbotellarRequest;
import com.molinero.bodega.accion.EmbotellarService;
import com.molinero.bodega.accion.OpcionesEmbotelladoResponse;
import com.molinero.bodega.botella.BotellaResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/acciones")
@RequiredArgsConstructor
public class AccionController {

    private final EmbotellarService embotellarService;

    @GetMapping("/embotellar/opciones")
    public OpcionesEmbotelladoResponse opciones(@RequestParam Long vinoId) {
        return embotellarService.calcularOpciones(vinoId);
    }

    @PostMapping("/embotellar")
    @ResponseStatus(HttpStatus.CREATED)
    public BotellaResponse embotellar(@Valid @RequestBody EmbotellarRequest request) {
        return embotellarService.embotellar(request);
    }
}
