package com.molinero.bodega.venta.application;

import com.molinero.bodega.botella.BotellaResponse;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.vino.VinoResponse;
import com.molinero.bodega.vino.VinoService;
import com.molinero.bodega.venta.*;
import com.molinero.bodega.venta.domain.Venta;
import com.molinero.bodega.venta.infrastructure.persistence.VentaRepository;
import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VentaServiceImpl implements VentaService {

    private final VentaRepository ventaRepository;
    private final BotellaService botellaService;
    private final VinoService vinoService;

    @Override
    public Page<VentaResponse> findAll(Pageable pageable) {
        return ventaRepository.findAll(pageable).map(VentaResponse::from);
    }

    @Override
    public Page<VentaResponse> buscar(LocalDate desde, LocalDate hasta, Long botellaId, Pageable pageable) {
        return ventaRepository.findAll(filtro(desde, hasta, botellaId), pageable).map(VentaResponse::from);
    }

    /**
     * Agrega en memoria: el vino de cada venta está en otros módulos (venta → botella → vino) y no se puede unir por
     * SQL sin romper sus límites. Suficiente para el volumen de una bodega; con muchos años de ventas, acotar fechas.
     */
    @Override
    public VentaResumenResponse resumen(LocalDate desde, LocalDate hasta) {
        var ventas = ventaRepository.findAll(filtro(desde, hasta, null), Sort.by("fecha"));
        var botellas = botellaService.findAllById(ventas.stream().map(Venta::getBotellaId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(BotellaResponse::id, Function.identity()));
        var vinoIds = botellas.values().stream().map(BotellaResponse::vinoId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        var vinos = vinoService.findAllById(vinoIds).stream()
                .collect(Collectors.toMap(VinoResponse::id, VinoResponse::nombre));

        record Clave(String periodo, Long vinoId) {}
        var acumulado = new HashMap<Clave, VentaResumenResponse.Linea>();
        for (var venta : ventas) {
            var botella = botellas.get(venta.getBotellaId());
            var vinoId = botella == null ? null : botella.vinoId();
            var clave = new Clave(YearMonth.from(venta.getFecha()).toString(), vinoId);
            var importe = venta.getPrecioUnitario().multiply(BigDecimal.valueOf(venta.getCantidad()));
            acumulado.merge(clave,
                    new VentaResumenResponse.Linea(clave.periodo(), vinoId, nombreVino(vinoId, vinos),
                            venta.getCantidad(), importe),
                    (a, b) -> new VentaResumenResponse.Linea(a.periodo(), a.vinoId(), a.vino(),
                            a.unidades() + b.unidades(), a.importe().add(b.importe())));
        }
        var lineas = acumulado.values().stream()
                .sorted(Comparator.comparing(VentaResumenResponse.Linea::periodo)
                        .thenComparing(VentaResumenResponse.Linea::vino))
                .toList();
        int unidades = lineas.stream().mapToInt(VentaResumenResponse.Linea::unidades).sum();
        var importe = lineas.stream().map(VentaResumenResponse.Linea::importe).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new VentaResumenResponse(desde, hasta, unidades, importe, lineas);
    }

    private static String nombreVino(Long vinoId, Map<Long, String> vinos) {
        if (vinoId == null) return "Sin vino";
        return vinos.getOrDefault(vinoId, "Vino #" + vinoId);
    }

    private static Specification<Venta> filtro(LocalDate desde, LocalDate hasta, Long botellaId) {
        return (raiz, consulta, cb) -> {
            var condiciones = new ArrayList<Predicate>();
            if (desde != null) condiciones.add(cb.greaterThanOrEqualTo(raiz.get("fecha"), desde.atStartOfDay()));
            if (hasta != null) condiciones.add(cb.lessThan(raiz.get("fecha"), hasta.plusDays(1).atStartOfDay()));
            if (botellaId != null) condiciones.add(cb.equal(raiz.get("botellaId"), botellaId));
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    @Override
    public VentaResponse findById(Long id) {
        return VentaResponse.from(entity(id));
    }

    @Override
    @Transactional
    public VentaResponse create(VentaRequest request) {
        var venta = new Venta();
        venta.setFecha(LocalDateTime.now());
        venta.setBotellaId(request.botellaId());
        venta.setCantidad(request.cantidad());
        venta.setPrecioUnitario(request.precioUnitario());
        venta.setObservaciones(request.observaciones());
        venta = ventaRepository.save(venta);
        // Tras guardar, para que el movimiento lleve el número de venta; si no hay stock, la transacción se deshace entera.
        botellaService.decrementarCantidad(request.botellaId(), request.cantidad(),
                OrigenMovimiento.de(MotivoMovimiento.VENTA, "Venta #" + venta.getId()));
        return VentaResponse.from(venta);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        var venta = entity(id);
        botellaService.incrementarCantidad(venta.getBotellaId(), venta.getCantidad(),
                OrigenMovimiento.de(MotivoMovimiento.VENTA_ANULADA, "Venta #" + venta.getId() + " borrada"));
        ventaRepository.delete(venta);
    }

    private Venta entity(Long id) {
        return ventaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Venta no encontrada: " + id));
    }
}
