package com.molinero.bodega.escaneo.infrastructure.web;

import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.canula.CanulaService;
import com.molinero.bodega.corcho.CorchoService;
import com.molinero.bodega.escaneo.EscaneoResponse;
import com.molinero.bodega.etiqueta.EtiquetaService;
import com.molinero.bodega.lote.LoteService;
import com.molinero.bodega.material_auxiliar.MaterialAuxiliarService;
import com.molinero.bodega.producto_enologico.ProductoEnologicoService;
import com.molinero.bodega.vino.VinoService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/escaneo")
@RequiredArgsConstructor
public class EscaneoController {

    private final CodigoBarrasService codigoBarrasService;
    private final BarricaService barricaService;
    private final BotellaService botellaService;
    private final CorchoService corchoService;
    private final CanulaService canulaService;
    private final EtiquetaService etiquetaService;
    private final LoteService loteService;
    private final MaterialAuxiliarService materialAuxiliarService;
    private final ProductoEnologicoService productoEnologicoService;
    private final VinoService vinoService;

    /**
     * Resuelve el código con una consulta al registro común y carga la entidad a la que apunta. Antes probaba hasta
     * nueve tablas seguidas, usando la excepción de "no encontrado" para pasar a la siguiente.
     */
    @GetMapping("/{codigoBarras}")
    public EscaneoResponse escanear(@PathVariable String codigoBarras) {
        var asignado = codigoBarrasService.buscar(codigoBarras)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No se encontró ningún elemento con código de barras: " + codigoBarras));
        var id = asignado.entidadId();
        var tipo = asignado.tipo().name().toLowerCase();
        return switch (asignado.tipo()) {
            case BARRICA -> { var b = barricaService.findById(id); yield new EscaneoResponse(tipo, id, b.nombre(), b); }
            case BOTELLA -> new EscaneoResponse(tipo, id, "Botella #" + id, botellaService.findById(id));
            case CORCHO -> { var c = corchoService.findById(id); yield new EscaneoResponse(tipo, id, c.nombre(), c); }
            case CANULA -> { var c = canulaService.findById(id); yield new EscaneoResponse(tipo, id, c.nombre(), c); }
            case ETIQUETA -> { var e = etiquetaService.findById(id); yield new EscaneoResponse(tipo, id, e.nombre(), e); }
            case LOTE -> { var l = loteService.findById(id); yield new EscaneoResponse(tipo, id, l.codigo(), l); }
            case MATERIAL_AUXILIAR -> {
                var m = materialAuxiliarService.findById(id);
                yield new EscaneoResponse(tipo, id, m.nombre(), m);
            }
            case PRODUCTO_ENOLOGICO -> {
                var p = productoEnologicoService.findById(id);
                yield new EscaneoResponse(tipo, id, p.nombre(), p);
            }
            case VINO -> { var v = vinoService.findById(id); yield new EscaneoResponse(tipo, id, v.nombre(), v); }
        };
    }
}
