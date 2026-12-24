package com.molinero.bodega.escaneo.application;

import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.TipoRecipiente;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.codigobarras.AsignadorCodigo;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.escaneo.EtiquetaCodigoResponse;
import com.molinero.bodega.lote.LoteService;
import com.molinero.bodega.vino.VinoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Datos de las pegatinas con código de barras: asigna un código generado a las fichas que no tienen (cada una en su
 * transacción, en su módulo) y añade el nombre y una segunda línea.
 */
@Component
@RequiredArgsConstructor
public class EtiquetasCodigo {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final List<AsignadorCodigo> asignadores;
    private final ResolutorEntidades resolutor;
    private final BarricaService barricaService;
    private final BotellaService botellaService;
    private final LoteService loteService;
    private final VinoService vinoService;

    public List<EtiquetaCodigoResponse> preparar(TipoCodigo tipo, List<Long> ids) {
        var asignador = porTipo().get(tipo);
        return ids.stream().distinct().map(id -> {
            var codigo = asignador.asegurarCodigo(id);
            return switch (tipo) {
                case BOTELLA -> botella(id, codigo);
                case BARRICA -> {
                    var b = barricaService.findById(id);
                    var litros = b.capacidad().stripTrailingZeros().toPlainString() + " L";
                    var detalle = b.tipoRecipiente() == TipoRecipiente.BARRICA ? litros : b.tipoRecipiente().texto() + " · " + litros;
                    yield etiqueta(tipo, id, codigo, b.nombre(), detalle);
                }
                case LOTE -> {
                    var l = loteService.findById(id);
                    yield etiqueta(tipo, id, codigo, l.codigo(), "Cosecha " + l.anoCosecha());
                }
                default -> etiqueta(tipo, id, codigo, resolutor.resolver(tipo, id).nombre(), null);
            };
        }).toList();
    }

    /** En la botella el nombre es el vino, que es lo que se reconoce en la nave. */
    private EtiquetaCodigoResponse botella(Long id, String codigo) {
        var b = botellaService.findById(id);
        var nombre = b.vinoId() != null ? vinoService.findById(b.vinoId()).nombre() : "Botella #" + id;
        var detalle = "Botella #" + id
                + (b.fechaEmbotellado() != null ? " · " + FECHA.format(b.fechaEmbotellado()) : "");
        return etiqueta(TipoCodigo.BOTELLA, id, codigo, nombre, detalle);
    }

    private static EtiquetaCodigoResponse etiqueta(TipoCodigo tipo, Long id, String codigo, String nombre, String detalle) {
        return new EtiquetaCodigoResponse(tipo.name().toLowerCase(), id, codigo, nombre, detalle);
    }

    /** Asocia el código de un paquete a un material que ya tiene ficha pero no código. */
    public void asociar(TipoCodigo tipo, Long id, String codigo) {
        porTipo().get(tipo).asociarCodigo(id, codigo);
    }

    private Map<TipoCodigo, AsignadorCodigo> porTipo() {
        var mapa = new EnumMap<TipoCodigo, AsignadorCodigo>(TipoCodigo.class);
        asignadores.forEach(a -> mapa.put(a.tipo(), a));
        return mapa;
    }
}
