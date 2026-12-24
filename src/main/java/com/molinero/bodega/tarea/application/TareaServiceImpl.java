package com.molinero.bodega.tarea.application;

import org.springframework.data.domain.Sort;
import com.molinero.bodega.tarea.infrastructure.persistence.TareaRecurrenteRepository;
import com.molinero.bodega.tarea.domain.TareaRecurrente;
import com.molinero.bodega.tarea.RecurrenciaResponse;
import com.molinero.bodega.tarea.RecurrenciaRequest;
import com.molinero.bodega.accion.EmbotellarRequest;
import com.molinero.bodega.accion.EmbotellarService;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.operacion.DestinoTrasiego;
import com.molinero.bodega.operacion.OperacionService;
import com.molinero.bodega.operacion.TrasiegoRequest;
import com.molinero.bodega.tarea.*;
import com.molinero.bodega.tarea.domain.TareaProgramada;
import com.molinero.bodega.tarea.infrastructure.persistence.TareaProgramadaRepository;
import com.molinero.bodega.vino.VinoService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class TareaServiceImpl implements TareaService {

    /** Longitud por defecto de la columna {@code error_detalle}. */
    private static final int MAX_ERROR_DETALLE = 255;

    private final TareaProgramadaRepository tareaRepository;
    private final BarricaService barricaService;
    private final VinoService vinoService;
    private final EmbotellarService embotellarService;
    private final OperacionService operacionService;
    private final TransactionOperations transaccion;
    private final TareaRecurrenteRepository recurrenteRepository;

    @Override
    public Page<TareaResponse> findAll(Pageable pageable) {
        return tareaRepository.findAll(pageable).map(TareaResponse::from);
    }

    @Override
    public Page<TareaResponse> buscar(EstadoTarea estado, TipoTarea tipo, LocalDate desde, LocalDate hasta,
                                      Pageable pageable) {
        Specification<TareaProgramada> filtro = (raiz, consulta, cb) -> {
            var condiciones = new ArrayList<Predicate>();
            if (estado != null) condiciones.add(cb.equal(raiz.get("estado"), estado));
            if (tipo != null) condiciones.add(cb.equal(raiz.get("tipo"), tipo));
            if (desde != null) condiciones.add(cb.greaterThanOrEqualTo(raiz.get("fechaProgramada"), desde.atStartOfDay()));
            if (hasta != null) condiciones.add(cb.lessThan(raiz.get("fechaProgramada"), hasta.plusDays(1).atStartOfDay()));
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
        return tareaRepository.findAll(filtro, pageable).map(TareaResponse::from);
    }

    @Override
    public TareaResponse findById(Long id) {
        return TareaResponse.from(entity(id));
    }

    @Override
    public List<TareaResponse> findByEstado(EstadoTarea estado) {
        return tareaRepository.findByEstado(estado).stream().map(TareaResponse::from).toList();
    }

    @Override
    @Transactional
    public TareaResponse crear(TareaRequest request) {
        return TareaResponse.from(nueva(request, null));
    }

    @Override
    @Transactional
    public TareaResponse actualizar(Long id, TareaRequest request) {
        var tarea = tareaRepository.findByIdParaEditar(id)
                .orElseThrow(() -> new EntityNotFoundException("Tarea no encontrada: " + id));
        if (tarea.getEstado() != EstadoTarea.PENDIENTE) {
            throw new IllegalStateException(
                    "Solo se pueden editar tareas pendientes (estado actual: %s)".formatted(tarea.getEstado()));
        }
        comprobar(request);
        copiar(request, tarea);
        return TareaResponse.from(tareaRepository.save(tarea));
    }

    private TareaProgramada nueva(TareaRequest request, Long recurrenteId) {
        comprobar(request);
        var tarea = new TareaProgramada();
        tarea.setEstado(EstadoTarea.PENDIENTE);
        tarea.setRecurrenteId(recurrenteId);
        copiar(request, tarea);
        return tareaRepository.save(tarea);
    }

    private void comprobar(TareaRequest request) {
        // Lanzan EntityNotFoundException (404) si no existen; el validador ya exige los campos según el tipo.
        barricaService.findById(request.barricaId());
        if (request.vinoId() != null) {
            vinoService.findById(request.vinoId());
        }
        if (request.barricaDestinoId() != null) {
            barricaService.findById(request.barricaDestinoId());
            if (request.barricaDestinoId().equals(request.barricaId())) {
                throw new IllegalStateException("El origen no puede ser también destino del trasiego");
            }
        }
        // Un material borrado o una etiqueta en el hueco equivocado se descubría al ejecutar, con la tarea en ERROR.
        if (request.tipo() == TipoTarea.EMBOTELLADO) {
            embotellarService.comprobarMateriales(request.corchoId(), request.canulaId(),
                    request.etiquetaDelanteraId(), request.etiquetaTraseraId());
        }
    }

    private static void copiar(TareaRequest request, TareaProgramada tarea) {
        tarea.setTipo(request.tipo());
        tarea.setFechaProgramada(request.fechaProgramada());
        tarea.setBarricaId(request.barricaId());
        tarea.setVinoId(request.vinoId());
        tarea.setBarricaDestinoId(request.barricaDestinoId());
        tarea.setLitros(request.litros());
        tarea.setCantidadBotellas(request.cantidadBotellas());
        tarea.setLitrosPorBotella(request.litrosPorBotella());
        tarea.setCorchoId(request.corchoId());
        tarea.setCanulaId(request.canulaId());
        tarea.setEtiquetaDelanteraId(request.etiquetaDelanteraId());
        tarea.setEtiquetaTraseraId(request.etiquetaTraseraId());
        tarea.setObservaciones(request.observaciones());
    }

    @Override
    @Transactional
    public TareaResponse cancelar(Long id) {
        var tarea = entity(id);
        if (tarea.getEstado() != EstadoTarea.PENDIENTE) {
            throw new IllegalStateException(
                    "Solo se pueden cancelar tareas pendientes (estado actual: %s)".formatted(tarea.getEstado()));
        }
        tarea.setEstado(EstadoTarea.CANCELADA);
        return TareaResponse.from(tareaRepository.save(tarea));
    }

    @Override
    @Transactional
    public TareaResponse completarControl(Long id, Long barricaId, String referencia) {
        var tarea = entity(id);
        if (tarea.getTipo() != TipoTarea.QUIMICOS_CONTROLES) {
            throw new IllegalStateException("La tarea #%d no es de químicos/controles".formatted(id));
        }
        if (tarea.getEstado() != EstadoTarea.PENDIENTE) {
            throw new IllegalStateException(
                    "Solo se completan tareas pendientes (estado actual: %s)".formatted(tarea.getEstado()));
        }
        if (!tarea.getBarricaId().equals(barricaId)) {
            throw new IllegalStateException("La tarea #%d es de otro recipiente".formatted(id));
        }
        tarea.setEstado(EstadoTarea.COMPLETADA);
        tarea.setFechaEjecucion(LocalDateTime.now());
        log.info("Tarea {} completada con {}", id, referencia);
        return TareaResponse.from(tareaRepository.save(tarea));
    }

    @Override
    @Transactional
    public RecurrenciaResponse crearRecurrente(RecurrenciaRequest request) {
        var t = request.tarea();
        if (request.hasta() != null && request.hasta().isBefore(t.fechaProgramada().toLocalDate())) {
            throw new IllegalStateException("La fecha final de la repetición es anterior a la primera tarea");
        }
        var regla = new TareaRecurrente();
        regla.setTipo(t.tipo());
        regla.setBarricaId(t.barricaId());
        regla.setVinoId(t.vinoId());
        regla.setBarricaDestinoId(t.barricaDestinoId());
        regla.setLitros(t.litros());
        regla.setCantidadBotellas(t.cantidadBotellas());
        regla.setLitrosPorBotella(t.litrosPorBotella());
        regla.setCorchoId(t.corchoId());
        regla.setCanulaId(t.canulaId());
        regla.setEtiquetaDelanteraId(t.etiquetaDelanteraId());
        regla.setEtiquetaTraseraId(t.etiquetaTraseraId());
        regla.setObservaciones(t.observaciones());
        regla.setCadaN(request.cadaN());
        regla.setUnidad(request.unidad());
        regla.setHasta(request.hasta());
        regla.setProxima(t.fechaProgramada());
        regla = recurrenteRepository.save(regla);
        // La primera se crea ya (y valida la plantilla: si falla, no queda la regla).
        nueva(t, regla.getId());
        regla.setProxima(regla.siguiente(t.fechaProgramada()));
        return RecurrenciaResponse.from(regla);
    }

    @Override
    public List<RecurrenciaResponse> recurrentes() {
        return recurrenteRepository.findAll(Sort.by("id")).stream().map(RecurrenciaResponse::from).toList();
    }

    @Override
    @Transactional
    public RecurrenciaResponse activarRecurrente(Long id, boolean activa) {
        var regla = recurrenteRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Tarea recurrente no encontrada: " + id));
        regla.setActiva(activa);
        return RecurrenciaResponse.from(regla);
    }

    @Override
    public int generarRecurrentes() {
        var creadas = 0;
        for (var id : recurrenteRepository.findIdsActivas()) {
            try {
                if (Boolean.TRUE.equals(transaccion.execute(status -> generarSiguiente(id)))) creadas++;
            } catch (RuntimeException e) {
                log.warn("La tarea recurrente {} no pudo generar la siguiente y se desactiva: {}", id, e.getMessage());
                transaccion.executeWithoutResult(status -> recurrenteRepository.findById(id)
                        .ifPresent(r -> r.setActiva(false)));
            }
        }
        return creadas;
    }

    private boolean generarSiguiente(Long id) {
        var regla = recurrenteRepository.findById(id).orElse(null);
        if (regla == null || !regla.isActiva() || tareaRepository.tieneSinTerminar(id)) return false;
        // Hecha con retraso (o reactivada): la siguiente va en la primera fecha de la cadencia que no haya pasado.
        var fecha = regla.getProxima();
        var ahora = LocalDateTime.now();
        while (fecha.isBefore(ahora)) fecha = regla.siguiente(fecha);
        if (regla.getHasta() != null && fecha.toLocalDate().isAfter(regla.getHasta())) {
            regla.setActiva(false);
            return false;
        }
        nueva(regla.peticion(fecha), id);
        regla.setProxima(regla.siguiente(fecha));
        return true;
    }

    @Override
    public List<TareaResponse> findPendientesParaEjecutar() {
        return tareaRepository.findPendientesParaEjecutar(LocalDateTime.now()).stream()
                .map(TareaResponse::from).toList();
    }

    /**
     * Ejecuta una tarea en tres transacciones separadas, a propósito sin {@code @Transactional} en el método:
     * <ol>
     *   <li>Reserva la tarea pasándola de PENDIENTE a EN_PROCESO de forma atómica.</li>
     *   <li>Hace la operación de negocio y marca COMPLETADA. Si algo falla se deshace entera.</li>
     *   <li>Si la anterior falló, marca ERROR en una transacción nueva para que el estado sí se guarde.</li>
     * </ol>
     * Con una sola transacción, la excepción de un servicio {@code @Transactional} llamado dentro la marcaba como
     * rollback-only y el cambio a ERROR se perdía: la tarea volvía a PENDIENTE y se reintentaba sin fin.
     */
    @Override
    public TareaResponse ejecutar(Long id) {
        transaccion.executeWithoutResult(status -> reservar(id));
        try {
            return transaccion.execute(status -> {
                var tarea = entity(id);
                ejecutarOperacion(tarea);
                tarea.setEstado(EstadoTarea.COMPLETADA);
                tarea.setFechaEjecucion(LocalDateTime.now());
                return TareaResponse.from(tareaRepository.save(tarea));
            });
        } catch (RuntimeException e) {
            log.error("Error ejecutando tarea {}", id, e);
            return transaccion.execute(status -> {
                var tarea = entity(id);
                tarea.setEstado(EstadoTarea.ERROR);
                tarea.setErrorDetalle(detalleError(e));
                return TareaResponse.from(tareaRepository.save(tarea));
            });
        }
    }

    private void reservar(Long id) {
        if (tareaRepository.cambiarEstado(id, EstadoTarea.PENDIENTE, EstadoTarea.EN_PROCESO) == 0) {
            var tarea = entity(id);
            throw new IllegalStateException(
                    "Solo se pueden ejecutar tareas pendientes (estado actual: %s)".formatted(tarea.getEstado()));
        }
    }

    private void ejecutarOperacion(TareaProgramada tarea) {
        switch (tarea.getTipo()) {
            case VACIADO -> ejecutarVaciado(tarea);
            case LLENADO -> ejecutarLlenado(tarea);
            case QUIMICOS_CONTROLES -> ejecutarQuimicos(tarea);
            case LIMPIADO -> ejecutarLimpiado(tarea);
            case EMBOTELLADO -> ejecutarEmbotellado(tarea);
            case TRASIEGO -> ejecutarTrasiego(tarea);
        }
    }

    /** El mensaje puede ser nulo o más largo que la columna; si no cupiera, fallaría también el guardado del ERROR. */
    private static String detalleError(RuntimeException e) {
        var mensaje = Objects.requireNonNullElse(e.getMessage(), e.getClass().getSimpleName());
        return mensaje.length() > MAX_ERROR_DETALLE ? mensaje.substring(0, MAX_ERROR_DETALLE) : mensaje;
    }

    /** Referencia de los movimientos de stock que provoca la tarea. */
    private static String referencia(TareaProgramada tarea) {
        return "Tarea #" + tarea.getId();
    }

    private void ejecutarVaciado(TareaProgramada tarea) {
        barricaService.vaciar(tarea.getBarricaId(), referencia(tarea));
    }

    private void ejecutarLlenado(TareaProgramada tarea) {
        var barrica = barricaService.findById(tarea.getBarricaId());
        BigDecimal litros = tarea.getLitros() != null ? tarea.getLitros() : barrica.capacidad();
        barricaService.llenar(tarea.getBarricaId(), litros, tarea.getVinoId(), referencia(tarea));
    }

    private void ejecutarQuimicos(TareaProgramada tarea) {
        barricaService.findById(tarea.getBarricaId());
        log.info("Químicos/controles agregados a barrica {} - {}", tarea.getBarricaId(), tarea.getObservaciones());
    }

    private void ejecutarLimpiado(TareaProgramada tarea) {
        barricaService.limpiar(tarea.getBarricaId(), referencia(tarea));
        log.info("Barrica {} limpiada", tarea.getBarricaId());
    }

    private void ejecutarTrasiego(TareaProgramada tarea) {
        // Sin litros se pasa todo lo que tenga el origen en el momento de ejecutarse.
        var litros = tarea.getLitros() != null ? tarea.getLitros() : barricaService.findById(tarea.getBarricaId()).cantidad();
        if (litros.signum() == 0) {
            throw new IllegalStateException("La barrica de origen está vacía: no hay vino que trasegar");
        }
        operacionService.trasegar(new TrasiegoRequest(tarea.getBarricaId(),
                List.of(new DestinoTrasiego(tarea.getBarricaDestinoId(), litros)), null, tarea.getObservaciones()), tarea.getId());
    }

    private void ejecutarEmbotellado(TareaProgramada tarea) {
        // Antes se embotellaban 0 botellas en silencio; ahora la tarea queda en ERROR con el motivo.
        if (tarea.getCantidadBotellas() == null || tarea.getCantidadBotellas() <= 0) {
            throw new IllegalStateException("La tarea de embotellado no indica un número de botellas válido");
        }
        var request = new EmbotellarRequest(
                tarea.getVinoId(),
                tarea.getBarricaId(),
                tarea.getCantidadBotellas(),
                tarea.getCorchoId(),
                tarea.getCanulaId(),
                tarea.getEtiquetaDelanteraId(),
                tarea.getEtiquetaTraseraId(),
                tarea.getLitrosPorBotella()
        );
        embotellarService.embotellar(request);
    }

    private TareaProgramada entity(Long id) {
        return tareaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Tarea no encontrada: " + id));
    }
}
