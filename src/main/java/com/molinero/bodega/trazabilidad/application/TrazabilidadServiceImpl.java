package com.molinero.bodega.trazabilidad.application;

import com.molinero.bodega.analisis.AnalisisResponse;
import com.molinero.bodega.analisis.AnalisisService;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.botella.BotellaResponse;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.lote.LoteResponse;
import com.molinero.bodega.lote.LoteService;
import com.molinero.bodega.movimiento.MovimientoResponse;
import com.molinero.bodega.movimiento.MovimientoService;
import com.molinero.bodega.movimiento.TipoStock;
import com.molinero.bodega.operacion.DestinoTrasiego;
import com.molinero.bodega.operacion.OperacionResponse;
import com.molinero.bodega.operacion.OperacionService;
import com.molinero.bodega.producto_enologico.ProductoEnologicoService;
import com.molinero.bodega.tarea.EstadoTarea;
import com.molinero.bodega.tarea.TareaService;
import com.molinero.bodega.tarea.TipoTarea;
import com.molinero.bodega.trazabilidad.ComponenteTraza;
import com.molinero.bodega.trazabilidad.EventoTraza;
import com.molinero.bodega.trazabilidad.TipoEvento;
import com.molinero.bodega.trazabilidad.TrazabilidadBotella;
import com.molinero.bodega.trazabilidad.TrazabilidadService;
import com.molinero.bodega.vino.VinoService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class TrazabilidadServiceImpl implements TrazabilidadService {

    /** Tope de lo que se lee de cada fuente para una línea de tiempo. */
    private static final PageRequest TODO = PageRequest.of(0, 2000);
    /** Niveles de coupage dentro de coupage que se recorren desde una botella. */
    private static final int PROFUNDIDAD_COUPAGE = 5;
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private static final Comparator<EventoTraza> RECIENTE_PRIMERO =
            Comparator.comparing(EventoTraza::fecha, Comparator.nullsFirst(Comparator.<LocalDateTime>naturalOrder()))
                    .reversed();

    private final BarricaService barricaService;
    private final VinoService vinoService;
    private final LoteService loteService;
    private final BotellaService botellaService;
    private final OperacionService operacionService;
    private final AnalisisService analisisService;
    private final MovimientoService movimientoService;
    private final TareaService tareaService;
    private final ProductoEnologicoService productoService;

    @Override
    public List<EventoTraza> deBarrica(Long barricaId) {
        barricaService.findById(barricaId);  // 404 si no existe
        var nombres = new Nombres();
        var eventos = new ArrayList<EventoTraza>();
        for (var m : movimientoService.buscar(TipoStock.BARRICA, barricaId, null, null, null, TODO)) {
            var tipo = tipoDe(m);
            if (tipo != null) eventos.add(evento(m, tipo, barricaId, nombres));
        }
        operacionService.buscar(barricaId, TODO).forEach(o -> eventos.add(evento(o, barricaId, nombres)));
        analisisService.buscar(barricaId, null, null, null, TODO).forEach(a -> eventos.add(evento(a, nombres)));
        eventos.sort(RECIENTE_PRIMERO);
        return eventos;
    }

    @Override
    public List<EventoTraza> deVino(Long vinoId) {
        vinoService.findById(vinoId);  // 404 si no existe
        return deVino(vinoId, new Nombres());
    }

    private List<EventoTraza> deVino(Long vinoId, Nombres nombres) {
        var eventos = new ArrayList<EventoTraza>();
        operacionService.buscarPorVino(vinoId).forEach(o -> eventos.add(evento(o, null, nombres)));
        analisisService.buscar(null, vinoId, null, null, TODO).forEach(a -> eventos.add(evento(a, nombres)));
        tareaService.buscar(EstadoTarea.COMPLETADA, TipoTarea.LLENADO, null, null, TODO).stream()
                .filter(t -> vinoId.equals(t.vinoId()))
                .forEach(t -> eventos.add(new EventoTraza(t.fechaEjecucion(), TipoEvento.LLENADO, t.barricaId(),
                        nombres.barrica(t.barricaId()), vinoId, nombres.vino(vinoId),
                        "Llenado de %s con %s".formatted(nombres.barrica(t.barricaId()),
                                t.litros() != null ? litros(t.litros()) : "lo que cabía"),
                        null, "Tarea #" + t.id(), false)));
        botellaService.findByVinoId(vinoId).forEach(b -> eventos.add(evento(b, nombres)));
        eventos.sort(RECIENTE_PRIMERO);
        return eventos;
    }

    @Override
    public List<ComponenteTraza> composicion(Long vinoId) {
        return composicion(vinoId, new Nombres());
    }

    private List<ComponenteTraza> composicion(Long vinoId, Nombres nombres) {
        var partes = vinoService.composicion(vinoId);
        var total = partes.stream().map(c -> c.litros()).reduce(BigDecimal.ZERO, BigDecimal::add);
        return partes.stream()
                .map(c -> new ComponenteTraza(c.vinoId(), nombres.vino(c.vinoId()), c.litros(),
                        total.signum() == 0 ? BigDecimal.ZERO
                                : c.litros().multiply(CIEN).divide(total, 1, RoundingMode.HALF_UP)))
                .toList();
    }

    @Override
    public TrazabilidadBotella deBotella(Long botellaId) {
        var nombres = new Nombres();
        var botella = botellaService.findById(botellaId);
        var vinoId = botella.vinoId();
        LoteResponse lote = null;
        List<ComponenteTraza> composicion = List.of();
        var eventos = new ArrayList<EventoTraza>();
        if (vinoId != null) {
            var vino = vinoService.findById(vinoId);
            if (vino.loteId() != null) {
                try {
                    lote = loteService.findById(vino.loteId());
                } catch (EntityNotFoundException e) {
                    lote = null;
                }
            }
            composicion = composicion(vinoId, nombres);
            // El vino y, si es un coupage, los vinos que lo forman (y los de estos), hasta el embotellado.
            var pendientes = new ArrayDeque<Long>(List.of(vinoId));
            var vistos = new HashSet<Long>();
            for (int nivel = 0; nivel <= PROFUNDIDAD_COUPAGE && !pendientes.isEmpty(); nivel++) {
                var siguientes = new ArrayDeque<Long>();
                for (var id : pendientes) {
                    if (!vistos.add(id)) continue;
                    deVino(id, nombres).stream()
                            .filter(e -> e.tipo() != TipoEvento.EMBOTELLADO)
                            .filter(e -> antesDe(e, botella.fechaEmbotellado()))
                            .forEach(eventos::add);
                    vinoService.composicion(id).forEach(c -> siguientes.add(c.vinoId()));
                }
                pendientes = siguientes;
            }
        }
        eventos.add(evento(botella, nombres));
        eventos.sort(RECIENTE_PRIMERO);

        var recipientes = new LinkedHashSet<String>();
        eventos.reversed().stream().map(EventoTraza::barrica).filter(Objects::nonNull).forEach(recipientes::add);
        return new TrazabilidadBotella(botella.id(), botella.codigoBarras(), botella.fechaEmbotellado(),
                botella.cantidad(), vinoId, nombres.vino(vinoId), lote, botella.barricaId(),
                nombres.barrica(botella.barricaId()), composicion, List.copyOf(recipientes), eventos);
    }

    // --- Movimientos de stock del recipiente ---

    /** Los movimientos de trasiegos, rellenos, mermas y coupages salen de su operación, más completa. */
    private static TipoEvento tipoDe(MovimientoResponse m) {
        return switch (m.motivo()) {
            case SALDO_INICIAL, ALTA -> TipoEvento.ALTA;
            case EDICION, AJUSTE, ENTRADA -> TipoEvento.AJUSTE;
            case LLENADO -> TipoEvento.LLENADO;
            case VACIADO -> TipoEvento.VACIADO;
            case LIMPIEZA -> TipoEvento.LIMPIEZA;
            case EMBOTELLADO -> TipoEvento.EMBOTELLADO;
            default -> null;
        };
    }

    private static EventoTraza evento(MovimientoResponse m, TipoEvento tipo, Long barricaId, Nombres nombres) {
        var cambio = m.cantidad().signum() > 0 ? "+" + litros(m.cantidad()) : litros(m.cantidad());
        var texto = "%s (queda en %s)".formatted(cambio, litros(m.cantidadResultante()));
        if (m.referencia() != null) texto += " · " + m.referencia();
        if (m.observaciones() != null) texto += " · " + m.observaciones();
        return new EventoTraza(m.fecha(), tipo, barricaId, nombres.barrica(barricaId), null, null, texto,
                m.usuario(), "Movimiento #" + m.id(), false);
    }

    // --- Operaciones de bodega ---

    /** @param barricaId recipiente desde el que se mira (nulo: desde el vino) */
    private EventoTraza evento(OperacionResponse o, Long barricaId, Nombres nombres) {
        var tipo = TipoEvento.valueOf(o.tipo().name());
        var destinos = o.destinos() == null ? List.<DestinoTrasiego>of() : o.destinos();
        var origenes = o.origenes() == null ? List.<DestinoTrasiego>of() : o.origenes();
        String texto;
        Long recipiente = barricaId != null ? barricaId : o.barricaOrigenId();
        switch (o.tipo()) {
            case TRASIEGO, RELLENO -> {
                var accion = o.tipo().name().equals("RELLENO") ? "Relleno" : "Trasiego";
                var recibido = litrosEn(destinos, barricaId);
                if (recibido != null) {
                    texto = "Recibe %s de %s (%s)".formatted(litros(recibido), nombres.barrica(o.barricaOrigenId()),
                            accion.toLowerCase());
                } else {
                    texto = "%s de %s a %s".formatted(accion, litros(o.litros()), lista(destinos, nombres));
                    if (o.mermaLitros() != null && o.mermaLitros().signum() > 0) {
                        texto += " · merma " + litros(o.mermaLitros());
                    }
                }
            }
            case MERMA -> texto = "Merma de " + litros(o.mermaLitros() != null ? o.mermaLitros() : o.litros());
            case COUPAGE -> {
                var sale = litrosEn(origenes, barricaId);
                var entra = litrosEn(destinos, barricaId);
                var vino = nombres.vino(o.vinoId());
                if (sale != null) texto = "Sale %s al coupage %s".formatted(litros(sale), vino);
                else if (entra != null) texto = "Recibe %s del coupage %s".formatted(litros(entra), vino);
                else texto = "Mezcla de %s en %s, que da %s".formatted(lista(origenes, nombres), lista(destinos, nombres), vino);
                if (recipiente == null && !destinos.isEmpty()) recipiente = destinos.getFirst().barricaId();
            }
            case TRATAMIENTO -> {
                String producto;
                String unidad = "";
                String base = "";
                try {
                    var p = productoService.findById(o.productoEnologicoId());
                    producto = p.nombre();
                    unidad = p.unidad().simbolo();
                    base = p.unidad().base();
                } catch (EntityNotFoundException e) {
                    producto = "producto #" + o.productoEnologicoId();
                }
                texto = "Tratamiento con %s: %s %s".formatted(producto, numero(o.cantidadProducto()), unidad).trim();
                if (o.dosis() != null) texto += " (%s %s/hL)".formatted(numero(o.dosis()), base);
            }
            default -> texto = o.tipo().name();
        }
        if (o.observaciones() != null && !o.observaciones().isBlank()) texto += " · " + o.observaciones();
        return new EventoTraza(o.fecha(), tipo, recipiente, nombres.barrica(recipiente), o.vinoId(),
                nombres.vino(o.vinoId()), texto, o.usuario(), "Operación #" + o.id(), false);
    }

    // --- Análisis y embotellados ---

    private static EventoTraza evento(AnalisisResponse a, Nombres nombres) {
        var valores = a.valores().entrySet().stream()
                .map(v -> "%s %s %s".formatted(v.getKey().nombre(), numero(v.getValue()), v.getKey().unidad()).trim())
                .collect(Collectors.joining(" · "));
        var texto = (a.laboratorio() != null ? a.laboratorio() + ": " : "") + (valores.isEmpty() ? "Sin valores" : valores);
        if (!a.fueraDeRango().isEmpty()) {
            texto += " · fuera de rango: " + a.fueraDeRango().stream().map(f -> f.parametro().nombre())
                    .collect(Collectors.joining(", "));
        }
        return new EventoTraza(a.fecha().atStartOfDay(), TipoEvento.ANALISIS, a.barricaId(),
                nombres.barrica(a.barricaId()), a.vinoId(), nombres.vino(a.vinoId()), texto, a.usuario(),
                "Análisis #" + a.id(), !a.fueraDeRango().isEmpty());
    }

    private static EventoTraza evento(BotellaResponse b, Nombres nombres) {
        var origen = b.barricaId() != null ? " de " + nombres.barrica(b.barricaId()) : "";
        return new EventoTraza(b.fechaEmbotellado(), TipoEvento.EMBOTELLADO, b.barricaId(),
                nombres.barrica(b.barricaId()), b.vinoId(), nombres.vino(b.vinoId()),
                "Embotellado: %d botellas%s".formatted(b.cantidad(), origen), null, "Botella #" + b.id(), false);
    }

    // --- Utilidades ---

    private static boolean antesDe(EventoTraza e, LocalDateTime limite) {
        return limite == null || e.fecha() == null || !e.fecha().isAfter(limite);
    }

    private static BigDecimal litrosEn(List<DestinoTrasiego> lista, Long barricaId) {
        if (barricaId == null) return null;
        return lista.stream().filter(d -> barricaId.equals(d.barricaId())).map(DestinoTrasiego::litros)
                .reduce(BigDecimal::add).orElse(null);
    }

    private static String lista(List<DestinoTrasiego> lista, Nombres nombres) {
        return lista.stream().map(d -> "%s (%s)".formatted(nombres.barrica(d.barricaId()), litros(d.litros())))
                .collect(Collectors.joining(", "));
    }

    private static String litros(BigDecimal l) {
        return numero(l) + " L";
    }

    private static String numero(BigDecimal n) {
        return n == null ? "-" : n.stripTrailingZeros().toPlainString();
    }

    /** Nombres de recipientes y vinos, leídos una vez por petición; los borrados salen como "#id". */
    private final class Nombres {
        private final Map<Long, String> barricas = new HashMap<>();
        private final Map<Long, String> vinos = new HashMap<>();

        String barrica(Long id) {
            return buscar(barricas, id, x -> barricaService.findById(x).nombre());
        }

        String vino(Long id) {
            return buscar(vinos, id, x -> vinoService.findById(x).nombre());
        }

        private String buscar(Map<Long, String> cache, Long id, Function<Long, String> lector) {
            if (id == null) return null;
            return cache.computeIfAbsent(id, x -> {
                try {
                    return lector.apply(x);
                } catch (EntityNotFoundException e) {
                    return "#" + x + " (borrado)";
                }
            });
        }
    }
}
