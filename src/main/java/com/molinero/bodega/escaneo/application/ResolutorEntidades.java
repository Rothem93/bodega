package com.molinero.bodega.escaneo.application;

import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.canula.CanulaService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.corcho.CorchoService;
import com.molinero.bodega.escaneo.EscaneoResponse;
import com.molinero.bodega.etiqueta.EtiquetaService;
import com.molinero.bodega.lote.LoteService;
import com.molinero.bodega.material_auxiliar.MaterialAuxiliarService;
import com.molinero.bodega.producto_enologico.ProductoEnologicoService;
import com.molinero.bodega.vino.VinoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Carga la entidad de un tipo de código con el servicio de su módulo, con su nombre para mostrar. */
@Component
@RequiredArgsConstructor
public class ResolutorEntidades {

    private final BarricaService barricaService;
    private final BotellaService botellaService;
    private final CorchoService corchoService;
    private final CanulaService canulaService;
    private final EtiquetaService etiquetaService;
    private final LoteService loteService;
    private final MaterialAuxiliarService materialAuxiliarService;
    private final ProductoEnologicoService productoEnologicoService;
    private final VinoService vinoService;

    public EscaneoResponse resolver(TipoCodigo tipo, Long id) {
        var nombreTipo = tipo.name().toLowerCase();
        return switch (tipo) {
            case BARRICA -> { var b = barricaService.findById(id); yield new EscaneoResponse(nombreTipo, id, b.nombre(), b); }
            case BOTELLA -> new EscaneoResponse(nombreTipo, id, "Botella #" + id, botellaService.findById(id));
            case CORCHO -> { var c = corchoService.findById(id); yield new EscaneoResponse(nombreTipo, id, c.nombre(), c); }
            case CANULA -> { var c = canulaService.findById(id); yield new EscaneoResponse(nombreTipo, id, c.nombre(), c); }
            case ETIQUETA -> { var e = etiquetaService.findById(id); yield new EscaneoResponse(nombreTipo, id, e.nombre(), e); }
            case LOTE -> { var l = loteService.findById(id); yield new EscaneoResponse(nombreTipo, id, l.codigo(), l); }
            case MATERIAL_AUXILIAR -> {
                var m = materialAuxiliarService.findById(id);
                yield new EscaneoResponse(nombreTipo, id, m.nombre(), m);
            }
            case PRODUCTO_ENOLOGICO -> {
                var p = productoEnologicoService.findById(id);
                yield new EscaneoResponse(nombreTipo, id, p.nombre(), p);
            }
            case VINO -> { var v = vinoService.findById(id); yield new EscaneoResponse(nombreTipo, id, v.nombre(), v); }
        };
    }
}
