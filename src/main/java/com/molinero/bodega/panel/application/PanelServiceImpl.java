package com.molinero.bodega.panel.application;

import com.molinero.bodega.panel.CrianzaCumplida;
import com.molinero.bodega.vino.VinoService;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.canula.CanulaService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.corcho.CorchoService;
import com.molinero.bodega.etiqueta.EtiquetaService;
import com.molinero.bodega.material_auxiliar.MaterialAuxiliarService;
import com.molinero.bodega.panel.PanelResponse;
import com.molinero.bodega.panel.PanelService;
import com.molinero.bodega.panel.StockBajo;
import com.molinero.bodega.producto_enologico.ProductoEnologicoService;
import com.molinero.bodega.tarea.EstadoTarea;
import com.molinero.bodega.tarea.TareaService;
import com.molinero.bodega.analisis.AnalisisService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
class PanelServiceImpl implements PanelService {

    private final BarricaService barricas;
    private final CorchoService corchos;
    private final CanulaService canulas;
    private final EtiquetaService etiquetas;
    private final ProductoEnologicoService productos;
    private final MaterialAuxiliarService materiales;
    private final TareaService tareas;
    private final AnalisisService analisis;
    private final VinoService vinos;
    private final int diasCaducidad;
    private final int maxTareasError;

    PanelServiceImpl(BarricaService barricas, CorchoService corchos, CanulaService canulas, EtiquetaService etiquetas,
                     ProductoEnologicoService productos, MaterialAuxiliarService materiales, TareaService tareas,
                     AnalisisService analisis, VinoService vinos,
                     @Value("${bodega.panel.dias-caducidad:30}") int diasCaducidad,
                     @Value("${bodega.panel.max-tareas-error:20}") int maxTareasError) {
        this.barricas = barricas;
        this.corchos = corchos;
        this.canulas = canulas;
        this.etiquetas = etiquetas;
        this.productos = productos;
        this.materiales = materiales;
        this.tareas = tareas;
        this.analisis = analisis;
        this.vinos = vinos;
        this.diasCaducidad = diasCaducidad;
        this.maxTareasError = maxTareasError;
    }

    @Override
    public PanelResponse alertas() {
        var hoy = LocalDate.now();
        var conError = tareas.buscar(EstadoTarea.ERROR, null, null, null,
                PageRequest.of(0, maxTareasError, Sort.by(Sort.Direction.DESC, "fechaProgramada")));
        var pendientes = tareas.buscar(EstadoTarea.PENDIENTE, null, null, hoy,
                Pageable.unpaged(Sort.by("fechaProgramada"))).getContent();
        return new PanelResponse(hoy, barricas.findBajoUmbral(), stockBajo(),
                productos.findCaducados(), productos.findProximosACaducar(diasCaducidad),
                conError.getContent(), conError.getTotalElements(), pendientes, analisis.ultimosFueraDeRango(), crianzaCumplida(hoy));
    }

    /** Recipientes con vino que han cumplido los meses de crianza del vino desde que se llenaron. */
    private List<CrianzaCumplida> crianzaCumplida(LocalDate hoy) {
        var resultado = new java.util.ArrayList<CrianzaCumplida>();
        for (var vino : vinos.findAll(Pageable.unpaged()).getContent()) {
            if (vino.mesesCrianza() == null) continue;
            for (var barrica : barricas.findByVinoId(vino.id())) {
                if (barrica.fechaLlenado() == null || barrica.cantidad().signum() == 0) continue;
                var llenado = barrica.fechaLlenado().toLocalDate();
                var cumplida = llenado.plusMonths(vino.mesesCrianza());
                if (!cumplida.isAfter(hoy)) {
                    resultado.add(new CrianzaCumplida(barrica.id(), barrica.nombre(), vino.id(), vino.nombre(), llenado,
                            vino.mesesCrianza(), cumplida));
                }
            }
        }
        resultado.sort(java.util.Comparator.comparing(CrianzaCumplida::cumplida));
        return resultado;
    }

    /** Materiales en su umbral o por debajo; primero los que tienen menos margen. */
    private List<StockBajo> stockBajo() {
        var lista = new ArrayList<StockBajo>();
        corchos.findBajoUmbral().forEach(c -> lista.add(
                new StockBajo(tipo(TipoCodigo.CORCHO), c.id(), c.nombre(), c.cantidad(), c.umbralWarning())));
        canulas.findBajoUmbral().forEach(c -> lista.add(
                new StockBajo(tipo(TipoCodigo.CANULA), c.id(), c.nombre(), c.cantidad(), c.umbralWarning())));
        etiquetas.findBajoUmbral().forEach(e -> lista.add(
                new StockBajo(tipo(TipoCodigo.ETIQUETA), e.id(), e.nombre(), e.cantidad(), e.umbralWarning())));
        productos.findBajoUmbral().forEach(p -> lista.add(
                new StockBajo(tipo(TipoCodigo.PRODUCTO_ENOLOGICO), p.id(), p.nombre(), p.cantidad(), p.umbralWarning(),
                        p.unidad().simbolo())));
        materiales.findBajoUmbral().forEach(m -> lista.add(
                new StockBajo(tipo(TipoCodigo.MATERIAL_AUXILIAR), m.id(), m.nombre(), m.cantidad(), m.umbralWarning())));
        lista.sort(Comparator.comparing((StockBajo s) -> s.cantidad().subtract(s.umbralWarning())).thenComparing(StockBajo::nombre));
        return lista;
    }

    private static String tipo(TipoCodigo tipo) {
        return tipo.name().toLowerCase();
    }
}
