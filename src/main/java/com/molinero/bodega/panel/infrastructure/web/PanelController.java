package com.molinero.bodega.panel.infrastructure.web;

import com.molinero.bodega.panel.PanelResponse;
import com.molinero.bodega.panel.PanelService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/panel")
@RequiredArgsConstructor
public class PanelController {

    private final PanelService panelService;

    @GetMapping
    public PanelResponse alertas() {
        return panelService.alertas();
    }
}
