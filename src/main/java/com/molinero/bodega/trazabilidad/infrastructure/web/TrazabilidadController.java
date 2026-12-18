package com.molinero.bodega.trazabilidad.infrastructure.web;

import com.molinero.bodega.trazabilidad.ComponenteTraza;
import com.molinero.bodega.trazabilidad.EventoTraza;
import com.molinero.bodega.trazabilidad.TrazabilidadBotella;
import com.molinero.bodega.trazabilidad.TrazabilidadService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trazabilidad")
@RequiredArgsConstructor
public class TrazabilidadController {

    private final TrazabilidadService trazabilidadService;

    @GetMapping("/barrica/{id}")
    public List<EventoTraza> barrica(@PathVariable Long id) {
        return trazabilidadService.deBarrica(id);
    }

    @GetMapping("/vino/{id}")
    public List<EventoTraza> vino(@PathVariable Long id) {
        return trazabilidadService.deVino(id);
    }

    @GetMapping("/vino/{id}/composicion")
    public List<ComponenteTraza> composicion(@PathVariable Long id) {
        return trazabilidadService.composicion(id);
    }

    @GetMapping("/botella/{id}")
    public TrazabilidadBotella botella(@PathVariable Long id) {
        return trazabilidadService.deBotella(id);
    }
}
