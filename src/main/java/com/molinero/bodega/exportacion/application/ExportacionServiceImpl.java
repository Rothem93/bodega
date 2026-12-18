package com.molinero.bodega.exportacion.application;

import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.canula.CanulaService;
import com.molinero.bodega.corcho.CorchoService;
import com.molinero.bodega.etiqueta.EtiquetaService;
import com.molinero.bodega.exportacion.ExportacionService;
import com.molinero.bodega.material_auxiliar.MaterialAuxiliarService;
import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.MovimientoResponse;
import com.molinero.bodega.movimiento.MovimientoService;
import com.molinero.bodega.movimiento.TipoStock;
import com.molinero.bodega.producto_enologico.ProductoEnologicoService;
import com.molinero.bodega.venta.VentaService;
import com.molinero.bodega.vino.VinoResponse;
import com.molinero.bodega.vino.VinoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ExportacionServiceImpl implements ExportacionService {

    /** Filas que se leen por consulta al recorrer un listado entero. */
    private static final int BLOQUE = 500;
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final BarricaService barricaService;
    private final BotellaService botellaService;
    private final CorchoService corchoService;
    private final CanulaService canulaService;
    private final EtiquetaService etiquetaService;
    private final ProductoEnologicoService productoService;
    private final MaterialAuxiliarService materialService;
    private final VinoService vinoService;
    private final MovimientoService movimientoService;
    private final VentaService ventaService;

    @Override
    public byte[] existencias() {
        var csv = new Csv("Tipo", "Id", "Nombre", "Código de barras", "Cantidad", "Unidad", "Umbral de aviso",
                "Bajo umbral", "Vino", "Capacidad (L)", "Ubicación", "Caducidad", "Detalle");

        var barricas = todo(p -> barricaService.findAll(conOrden(p, "nombre")));
        var botellas = todo(p -> botellaService.findAll(conOrden(p, "id")));
        var vinos = nombresDeVinos(barricas.stream().map(b -> b.vinoId()).toList(),
                botellas.stream().map(b -> b.vinoId()).toList());

        for (var b : barricas) {
            csv.texto(b.tipoRecipiente() != null ? b.tipoRecipiente().texto() : "Barrica").numero(b.id()).texto(b.nombre()).texto(b.codigoBarras())
                    .numero(b.cantidad()).texto("L").numero(b.umbralWarning())
                    .siNo(bajo(b.cantidad(), b.umbralWarning())).texto(vinos.get(b.vinoId()))
                    .numero(b.capacidad()).texto(ubicacion(b.zona(), b.fila(), b.altura())).texto(null)
                    .texto(b.fechaLlenado() != null && b.cantidad().signum() > 0
                            ? "Lleno desde " + FECHA.format(b.fechaLlenado()) : null)
                    .fin();
        }
        for (var b : botellas) {
            csv.texto("Botella").numero(b.id()).texto(vinos.getOrDefault(b.vinoId(), "Botella #" + b.id()))
                    .texto(b.codigoBarras()).numero(b.cantidad()).texto("botellas").texto(null).texto(null)
                    .texto(vinos.get(b.vinoId())).texto(null).texto(null).texto(null)
                    .texto(b.fechaEmbotellado() != null ? "Embotellada el " + FECHA.format(b.fechaEmbotellado()) : null)
                    .fin();
        }
        for (var c : todo(p -> corchoService.findAll(conOrden(p, "nombre")))) {
            material(csv, "Corcho", c.id(), c.nombre(), c.codigoBarras(), c.cantidad(), c.umbralWarning(), null);
        }
        for (var c : todo(p -> canulaService.findAll(conOrden(p, "nombre")))) {
            material(csv, "Cánula", c.id(), c.nombre(), c.codigoBarras(), c.cantidad(), c.umbralWarning(), null);
        }
        for (var e : todo(p -> etiquetaService.findAll(conOrden(p, "nombre")))) {
            material(csv, "Etiqueta", e.id(), e.nombre(), e.codigoBarras(), e.cantidad(), e.umbralWarning(),
                    e.posicion() != null ? "Posición " + e.posicion().name().toLowerCase() : null);
        }
        for (var m : todo(p -> materialService.findAll(conOrden(p, "nombre")))) {
            material(csv, "Material auxiliar", m.id(), m.nombre(), m.codigoBarras(), m.cantidad(), m.umbralWarning(), null);
        }
        var hoy = LocalDate.now();
        for (var p : todo(x -> productoService.findAll(conOrden(x, "nombre")))) {
            csv.texto("Producto enológico").numero(p.id()).texto(p.nombre()).texto(p.codigoBarras())
                    .numero(p.cantidad()).texto(p.unidad() != null ? p.unidad().simbolo() : null)
                    .numero(p.umbralWarning()).siNo(bajo(p.cantidad(), p.umbralWarning()))
                    .texto(null).texto(null).texto(null).fecha(p.fechaCaducidad())
                    .texto(p.fechaCaducidad() != null && p.fechaCaducidad().isBefore(hoy) ? "Caducado" : null)
                    .fin();
        }
        return csv.bytes();
    }

    @Override
    public byte[] movimientos(TipoStock tipo, Long entidadId, MotivoMovimiento motivo, LocalDate desde, LocalDate hasta) {
        var csv = new Csv("Fecha", "Tipo", "Id", "Nombre", "Motivo", "Cambio", "Queda", "Unidad", "Usuario",
                "Referencia", "Observaciones");
        List<MovimientoResponse> lista = todo(p -> movimientoService.buscar(tipo, entidadId, motivo, desde, hasta,
                PageRequest.of(p.getPageNumber(), p.getPageSize(), Sort.by("fecha", "id"))));
        for (var m : lista) {
            csv.fecha(m.fecha()).texto(capitalizar(m.tipo().descripcion())).numero(m.entidadId())
                    .texto(m.nombreEntidad()).texto(capitalizar(m.motivo().name().replace('_', ' ').toLowerCase()))
                    .numero(m.cantidad()).numero(m.cantidadResultante()).texto(m.tipo().unidad())
                    .texto(m.usuario()).texto(m.referencia()).texto(m.observaciones())
                    .fin();
        }
        return csv.bytes();
    }

    @Override
    public byte[] ventas(LocalDate desde, LocalDate hasta) {
        var csv = new Csv("Id", "Fecha", "Botella", "Vino", "Cantidad", "Precio unitario", "Total", "Observaciones");
        var ventas = todo(p -> ventaService.buscar(desde, hasta, null,
                PageRequest.of(p.getPageNumber(), p.getPageSize(), Sort.by("fecha", "id"))));
        var botellas = botellaService.findAllById(ventas.stream().map(v -> v.botellaId()).filter(Objects::nonNull)
                .collect(Collectors.toSet())).stream().collect(Collectors.toMap(b -> b.id(), b -> b));
        var vinos = nombresDeVinos(botellas.values().stream().map(b -> b.vinoId()).toList());
        var total = BigDecimal.ZERO;
        for (var v : ventas) {
            var botella = botellas.get(v.botellaId());
            csv.numero(v.id()).fecha(v.fecha()).numero(v.botellaId())
                    .texto(botella != null ? vinos.get(botella.vinoId()) : null).numero(v.cantidad())
                    .numero(v.precioUnitario()).numero(v.precioTotal()).texto(v.observaciones())
                    .fin();
            if (v.precioTotal() != null) total = total.add(v.precioTotal());
        }
        if (!ventas.isEmpty()) {
            csv.texto("Total").texto(null).texto(null).texto(null)
                    .numero(ventas.stream().mapToInt(v -> v.cantidad() == null ? 0 : v.cantidad()).sum())
                    .texto(null).numero(total).texto(null).fin();
        }
        return csv.bytes();
    }

    // --- Utilidades ---

    private static void material(Csv csv, String tipo, Long id, String nombre, String codigo, Integer cantidad,
                                 Integer umbral, String detalle) {
        csv.texto(tipo).numero(id).texto(nombre).texto(codigo).numero(cantidad).texto("unidades").numero(umbral)
                .siNo(umbral != null && cantidad != null && cantidad <= umbral)
                .texto(null).texto(null).texto(null).texto(null).texto(detalle)
                .fin();
    }

    /** Mismo criterio que el panel: en el umbral o por debajo. */
    private static boolean bajo(BigDecimal cantidad, BigDecimal umbral) {
        return umbral != null && cantidad != null && cantidad.compareTo(umbral) <= 0;
    }

    private static String ubicacion(String zona, String fila, String altura) {
        var partes = new ArrayList<String>();
        if (zona != null) partes.add(zona);
        if (fila != null) partes.add("fila " + fila);
        if (altura != null) partes.add("altura " + altura);
        return partes.isEmpty() ? null : String.join(" · ", partes);
    }

    private static String capitalizar(String s) {
        return s == null || s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    @SafeVarargs
    private Map<Long, String> nombresDeVinos(Collection<Long>... ids) {
        var todos = new HashSet<Long>();
        for (var lista : ids) lista.stream().filter(Objects::nonNull).forEach(todos::add);
        if (todos.isEmpty()) return Map.of();
        return vinoService.findAllById(todos).stream().collect(Collectors.toMap(VinoResponse::id, VinoResponse::nombre));
    }

    private static Pageable conOrden(Pageable p, String campo) {
        return PageRequest.of(p.getPageNumber(), p.getPageSize(), Sort.by(campo, "id"));
    }

    /** Recorre todas las páginas de un listado. */
    private static <T> List<T> todo(Function<Pageable, Page<T>> consulta) {
        var resultado = new ArrayList<T>();
        Page<T> pagina;
        int numero = 0;
        do {
            pagina = consulta.apply(PageRequest.of(numero++, BLOQUE));
            resultado.addAll(pagina.getContent());
        } while (pagina.hasNext());
        return resultado;
    }
}
