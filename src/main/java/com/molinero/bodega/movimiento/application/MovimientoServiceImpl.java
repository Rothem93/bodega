package com.molinero.bodega.movimiento.application;

import com.molinero.bodega.movimiento.*;
import com.molinero.bodega.movimiento.domain.MovimientoStock;
import com.molinero.bodega.movimiento.infrastructure.persistence.MovimientoStockRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;

@Service
public class MovimientoServiceImpl implements MovimientoService {

    /** Quien firma los movimientos que no vienen de una petición: el scheduler de tareas, la migración. */
    static final String USUARIO_SISTEMA = "sistema";

    private final MovimientoStockRepository repository;
    /**
     * Los gestores dependen de los servicios de cada módulo, que dependen de este servicio para registrar movimientos:
     * se resuelven en diferido para no crear un ciclo de beans.
     */
    private final ObjectProvider<GestorStock> proveedorGestores;
    private volatile Map<TipoStock, GestorStock> gestores;

    public MovimientoServiceImpl(MovimientoStockRepository repository, ObjectProvider<GestorStock> proveedorGestores) {
        this.repository = repository;
        this.proveedorGestores = proveedorGestores;
    }

    private Map<TipoStock, GestorStock> gestores() {
        if (gestores == null) {
            var mapa = new EnumMap<TipoStock, GestorStock>(TipoStock.class);
            proveedorGestores.orderedStream().forEach(g -> mapa.put(g.tipo(), g));
            gestores = mapa;
        }
        return gestores;
    }

    @Override
    @Transactional
    public void registrar(TipoStock tipo, Long entidadId, BigDecimal cambio, BigDecimal resultante, OrigenMovimiento origen) {
        if (cambio.signum() == 0) return;
        var movimiento = new MovimientoStock();
        movimiento.setTipo(tipo);
        movimiento.setEntidadId(entidadId);
        movimiento.setMotivo(origen.motivo());
        movimiento.setCantidad(cambio);
        movimiento.setCantidadResultante(resultante);
        movimiento.setFecha(LocalDateTime.now());
        movimiento.setUsuario(usuarioActual());
        movimiento.setReferencia(recortar(origen.referencia(), 255));
        movimiento.setObservaciones(recortar(origen.observaciones(), 500));
        repository.save(movimiento);
    }

    @Override
    public Page<MovimientoResponse> buscar(TipoStock tipo, Long entidadId, MotivoMovimiento motivo, LocalDate desde,
                                           LocalDate hasta, Pageable pageable) {
        return repository.findAll(filtro(tipo, entidadId, motivo, desde, hasta), pageable)
                .map(m -> MovimientoResponse.from(m, nombre(m.getTipo(), m.getEntidadId())));
    }

    @Override
    @Transactional
    public MovimientoResponse entrada(EntradaStockRequest request) {
        if (request.tipo() == TipoStock.BARRICA) {
            throw new IllegalStateException("Las barricas no admiten entradas: se llenan con una tarea de llenado");
        }
        var gestor = gestor(request.tipo());
        comprobarEnteros(request.tipo(), request.cantidad());
        gestor.entrada(request.entidadId(), request.cantidad(),
                new OrigenMovimiento(MotivoMovimiento.ENTRADA, request.referencia(), request.observaciones()));
        return ultimo(request.tipo(), request.entidadId());
    }

    @Override
    @Transactional
    public MovimientoResponse ajuste(AjusteStockRequest request) {
        var gestor = gestor(request.tipo());
        comprobarEnteros(request.tipo(), request.cantidadContada());
        gestor.fijar(request.entidadId(), request.cantidadContada(),
                new OrigenMovimiento(MotivoMovimiento.AJUSTE, null, request.observaciones()));
        return ultimo(request.tipo(), request.entidadId());
    }

    private GestorStock gestor(TipoStock tipo) {
        var gestor = gestores().get(tipo);
        if (gestor == null) throw new IllegalStateException("No hay gestor de stock para " + tipo);
        return gestor;
    }

    /** Corchos, botellas… no admiten 2,5 unidades. Es un error de la petición: 400. */
    private static void comprobarEnteros(TipoStock tipo, BigDecimal cantidad) {
        if (tipo.unidadesEnteras() && cantidad.stripTrailingZeros().scale() > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La cantidad de %s debe ser un número entero de %s".formatted(tipo.descripcion(), tipo.unidad()));
        }
    }

    /**
     * El movimiento que acaba de crear el servicio dueño del stock. Si no cambió nada (ajuste a la misma cantidad) no
     * hay movimiento nuevo y se devuelve el último, o null si no hay ninguno.
     */
    private MovimientoResponse ultimo(TipoStock tipo, Long entidadId) {
        var pagina = buscar(tipo, entidadId, null, null, null,
                org.springframework.data.domain.PageRequest.of(0, 1,
                        org.springframework.data.domain.Sort.by("id").descending()));
        return pagina.isEmpty() ? null : pagina.getContent().getFirst();
    }

    private String nombre(TipoStock tipo, Long id) {
        var gestor = gestores().get(tipo);
        return gestor == null ? null : gestor.nombre(id).orElse(null);
    }

    private static Specification<MovimientoStock> filtro(TipoStock tipo, Long entidadId, MotivoMovimiento motivo,
                                                         LocalDate desde, LocalDate hasta) {
        return (raiz, consulta, cb) -> {
            var condiciones = new ArrayList<Predicate>();
            if (tipo != null) condiciones.add(cb.equal(raiz.get("tipo"), tipo));
            if (entidadId != null) condiciones.add(cb.equal(raiz.get("entidadId"), entidadId));
            if (motivo != null) condiciones.add(cb.equal(raiz.get("motivo"), motivo));
            if (desde != null) condiciones.add(cb.greaterThanOrEqualTo(raiz.get("fecha"), desde.atStartOfDay()));
            if (hasta != null) condiciones.add(cb.lessThan(raiz.get("fecha"), hasta.plusDays(1).atStartOfDay()));
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    private static String usuarioActual() {
        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()
                || autenticacion instanceof AnonymousAuthenticationToken) {
            return USUARIO_SISTEMA;
        }
        return recortar(autenticacion.getName(), 100);
    }

    private static String recortar(String texto, int maximo) {
        if (texto == null || texto.isBlank()) return null;
        var limpio = texto.strip();
        return limpio.length() > maximo ? limpio.substring(0, maximo) : limpio;
    }
}
