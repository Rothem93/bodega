package com.molinero.bodega.operacion.application;

import com.molinero.bodega.barrica.BarricaResponse;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.operacion.CoupageRequest;
import com.molinero.bodega.operacion.DestinoTrasiego;
import com.molinero.bodega.operacion.MermaRequest;
import com.molinero.bodega.operacion.OperacionResponse;
import com.molinero.bodega.operacion.OperacionService;
import com.molinero.bodega.operacion.RellenoRequest;
import com.molinero.bodega.operacion.TipoOperacion;
import com.molinero.bodega.operacion.TrasiegoRequest;
import com.molinero.bodega.operacion.TratamientoRequest;
import com.molinero.bodega.operacion.VinoCoupage;
import com.molinero.bodega.operacion.domain.DestinoOperacion;
import com.molinero.bodega.operacion.domain.OperacionBodega;
import com.molinero.bodega.operacion.infrastructure.persistence.OperacionBodegaRepository;
import com.molinero.bodega.producto_enologico.ProductoEnologicoService;
import com.molinero.bodega.vino.ComponenteVino;
import com.molinero.bodega.vino.VinoRequest;
import com.molinero.bodega.vino.VinoResponse;
import com.molinero.bodega.vino.VinoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OperacionServiceImpl implements OperacionService {

    private static final String USUARIO_SISTEMA = "sistema";
    private static final Sort MAS_RECIENTE = Sort.by(Sort.Direction.DESC, "fecha", "id");

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private final OperacionBodegaRepository repository;
    private final BarricaService barricaService;
    private final VinoService vinoService;
    private final ProductoEnologicoService productoService;

    @Override
    @Transactional
    public OperacionResponse trasegar(TrasiegoRequest request, Long tareaId) {
        return mover(TipoOperacion.TRASIEGO, MotivoMovimiento.TRASIEGO, request.barricaOrigenId(), request.destinos(),
                request.mermaLitros(), request.observaciones(), tareaId);
    }

    @Override
    @Transactional
    public OperacionResponse rellenar(RellenoRequest request) {
        return mover(TipoOperacion.RELLENO, MotivoMovimiento.RELLENO, request.barricaOrigenId(), request.destinos(),
                null, request.observaciones(), null);
    }

    @Override
    @Transactional
    public OperacionResponse registrarMerma(MermaRequest request) {
        var barrica = barricaService.findById(request.barricaId()); // 404 si no existe
        if (barrica.vinoId() == null || barrica.cantidad().signum() == 0) {
            throw new IllegalStateException("La barrica '%s' no tiene vino".formatted(barrica.nombre()));
        }
        if (request.litros().compareTo(barrica.cantidad()) > 0) {
            throw new IllegalStateException("La barrica '%s' tiene %s L y se quieren dar por perdidos %s L"
                    .formatted(barrica.nombre(), texto(barrica.cantidad()), texto(request.litros())));
        }
        var operacion = guardar(TipoOperacion.MERMA, barrica.id(), barrica.vinoId(), BigDecimal.ZERO, request.litros(),
                List.of(), request.observaciones(), null);
        var referencia = "Operación #" + operacion.getId();
        barricaService.decrementarCantidad(barrica.id(), request.litros(),
                new OrigenMovimiento(MotivoMovimiento.MERMA, referencia, request.observaciones()));
        if (request.litros().compareTo(barrica.cantidad()) == 0) {
            barricaService.vaciar(barrica.id(), referencia);
        }
        return OperacionResponse.from(operacion);
    }

    @Override
    @Transactional
    public OperacionResponse coupage(CoupageRequest request) {
        var vistos = new HashSet<Long>();
        var origenes = new ArrayList<BarricaResponse>();
        var litrosPorVino = new LinkedHashMap<Long, BigDecimal>();
        for (var linea : request.origenes()) {
            if (!vistos.add(linea.barricaId())) {
                throw new IllegalStateException("Un recipiente aparece dos veces: júntalo en una línea");
            }
            var origen = barricaService.findById(linea.barricaId()); // 404 si no existe
            if (origen.vinoId() == null || origen.cantidad().signum() == 0) {
                throw new IllegalStateException("La barrica '%s' no tiene vino que sacar".formatted(origen.nombre()));
            }
            if (linea.litros().compareTo(origen.cantidad()) > 0) {
                throw new IllegalStateException("La barrica '%s' tiene %s L y se quieren sacar %s L"
                        .formatted(origen.nombre(), texto(origen.cantidad()), texto(linea.litros())));
            }
            origenes.add(origen);
            litrosPorVino.merge(origen.vinoId(), linea.litros(), BigDecimal::add);
        }
        if (litrosPorVino.size() < 2) {
            throw new IllegalStateException("Un coupage mezcla al menos dos vinos distintos; para juntar el mismo vino usa"
                    + " un trasiego");
        }
        for (var destino : request.destinos()) {
            if (!vistos.add(destino.barricaId())) {
                throw new IllegalStateException("Un recipiente no puede ser a la vez origen y destino, ni repetirse");
            }
        }
        var sale = suma(request.origenes());
        var entra = suma(request.destinos());
        if (sale.compareTo(entra) != 0) {
            throw new IllegalStateException(("Salen %s L de los orígenes y entran %s L en los destinos: deben coincidir"
                    + " (la merma se apunta aparte)").formatted(texto(sale), texto(entra)));
        }

        var vinoId = vinoResultante(request.vino(), litrosPorVino, sale);
        var operacion = guardar(TipoOperacion.COUPAGE, null, vinoId, entra, BigDecimal.ZERO, request.destinos(),
                request.observaciones(), null);
        request.origenes().forEach(o -> operacion.getOrigenes().add(new DestinoOperacion(o.barricaId(), o.litros())));
        repository.saveAndFlush(operacion);
        var referencia = "Operación #" + operacion.getId();
        var movimiento = new OrigenMovimiento(MotivoMovimiento.COUPAGE, referencia, request.observaciones());
        for (int i = 0; i < origenes.size(); i++) {
            var origen = origenes.get(i);
            var litros = request.origenes().get(i).litros();
            barricaService.decrementarCantidad(origen.id(), litros, movimiento);
            if (litros.compareTo(origen.cantidad()) == 0) {
                barricaService.vaciar(origen.id(), referencia);
            }
        }
        for (var destino : request.destinos()) {
            barricaService.recibir(destino.barricaId(), destino.litros(), vinoId, movimiento);
        }
        vinoService.sumarComposicion(vinoId, litrosPorVino.entrySet().stream()
                .map(e -> new ComponenteVino(e.getKey(), e.getValue())).toList());
        return OperacionResponse.from(operacion);
    }

    @Override
    @Transactional
    public List<OperacionResponse> tratar(TratamientoRequest request) {
        var producto = productoService.findById(request.productoEnologicoId()); // 404 si no existe
        if (producto.fechaCaducidad() != null && producto.fechaCaducidad().isBefore(LocalDate.now())) {
            throw new IllegalStateException("El producto '%s' caducó el %s".formatted(producto.nombre(),
                    producto.fechaCaducidad()));
        }
        var unidad = producto.unidad();
        var recipientes = new ArrayList<BarricaResponse>();
        var cantidades = new ArrayList<BigDecimal>();
        var vistos = new HashSet<Long>();
        for (var id : request.barricaIds()) {
            if (!vistos.add(id)) continue;
            var barrica = barricaService.findById(id); // 404 si no existe
            if (!barrica.tipoRecipiente().admiteTratamiento()) {
                throw new IllegalStateException("Solo se tratan barricas y depósitos: '%s' es una tina".formatted(barrica.nombre()));
            }
            if (barrica.vinoId() == null || barrica.cantidad().signum() == 0) {
                throw new IllegalStateException("La barrica '%s' no tiene vino que tratar".formatted(barrica.nombre()));
            }
            // litros / 100 × dosis, en la unidad base; pasado a la unidad del producto.
            var cantidad = barrica.cantidad().multiply(request.dosis())
                    .divide(CIEN.multiply(unidad.factor()), 3, RoundingMode.HALF_UP);
            if (cantidad.signum() == 0) {
                throw new IllegalStateException("Con esa dosis a '%s' le toca menos de 0,001 %s".formatted(
                        barrica.nombre(), unidad.simbolo()));
            }
            recipientes.add(barrica);
            cantidades.add(cantidad);
        }
        var total = cantidades.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(producto.cantidad()) > 0) {
            throw new IllegalStateException("El tratamiento necesita %s %s de '%s' y hay %s %s".formatted(texto(total),
                    unidad.simbolo(), producto.nombre(), texto(producto.cantidad()), unidad.simbolo()));
        }

        var resultado = new ArrayList<OperacionResponse>();
        for (int i = 0; i < recipientes.size(); i++) {
            var barrica = recipientes.get(i);
            var operacion = guardar(TipoOperacion.TRATAMIENTO, barrica.id(), barrica.vinoId(), barrica.cantidad(),
                    BigDecimal.ZERO, List.of(), request.observaciones(), null);
            operacion.setProductoEnologicoId(producto.id());
            operacion.setCantidadProducto(cantidades.get(i));
            operacion.setDosis(request.dosis());
            repository.saveAndFlush(operacion);
            productoService.decrementarCantidad(producto.id(), cantidades.get(i), new OrigenMovimiento(
                    MotivoMovimiento.TRATAMIENTO, "Operación #" + operacion.getId(), barrica.nombre()));
            resultado.add(OperacionResponse.from(operacion));
        }
        return resultado;
    }

    /** El vino existente indicado, o uno nuevo con el coste medio ponderado de los vinos que se mezclan. */
    private Long vinoResultante(VinoCoupage vino, Map<Long, BigDecimal> litrosPorVino, BigDecimal total) {
        boolean conId = vino.id() != null;
        boolean conNombre = vino.nombre() != null && !vino.nombre().isBlank();
        if (conId == conNombre) {
            throw new IllegalStateException("Indica el vino resultante: uno existente o el nombre de uno nuevo, no ambos");
        }
        if (conId) {
            return vinoService.findById(vino.id()).id(); // 404 si no existe
        }
        var costes = vinoService.findAllById(litrosPorVino.keySet()).stream()
                .collect(Collectors.toMap(VinoResponse::id, VinoResponse::coste));
        var coste = litrosPorVino.entrySet().stream()
                .map(e -> costes.getOrDefault(e.getKey(), BigDecimal.ZERO).multiply(e.getValue()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(total, 2, RoundingMode.HALF_UP);
        return vinoService.create(new VinoRequest(vino.nombre().strip(), vino.descripcion(), coste, vino.tipoUvaId(),
                vino.tipoVinoId(), null, null)).id();
    }

    private static BigDecimal suma(List<DestinoTrasiego> lineas) {
        return lineas.stream().map(DestinoTrasiego::litros).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Saca vino del origen hacia los destinos (y la merma), en la transacción de quien llama. En un RELLENO cada destino
     * debe tener ya el vino del origen; en un TRASIEGO también vale vacío ({@link BarricaService#recibir} lo comprueba).
     */
    private OperacionResponse mover(TipoOperacion tipo, MotivoMovimiento motivo, Long origenId,
                                    List<DestinoTrasiego> destinos, BigDecimal mermaLitros, String observaciones,
                                    Long tareaId) {
        var origen = barricaService.findById(origenId); // 404 si no existe
        if (origen.vinoId() == null || origen.cantidad().signum() == 0) {
            throw new IllegalStateException("La barrica '%s' no tiene vino que sacar".formatted(origen.nombre()));
        }
        var vistos = new HashSet<Long>();
        for (var destino : destinos) {
            if (destino.barricaId().equals(origen.id())) {
                throw new IllegalStateException("El origen no puede ser también destino");
            }
            if (!vistos.add(destino.barricaId())) {
                throw new IllegalStateException("Un mismo destino aparece dos veces: júntalo en una línea");
            }
            if (tipo == TipoOperacion.RELLENO) {
                var recipiente = barricaService.findById(destino.barricaId());
                if (!origen.vinoId().equals(recipiente.vinoId()) || recipiente.cantidad().signum() == 0) {
                    throw new IllegalStateException(("Solo se rellenan recipientes con el mismo vino; '%s' está vacío o"
                            + " tiene otro: usa un trasiego").formatted(recipiente.nombre()));
                }
            }
        }
        var litros = destinos.stream().map(DestinoTrasiego::litros).reduce(BigDecimal.ZERO, BigDecimal::add);
        var merma = mermaLitros != null ? mermaLitros : BigDecimal.ZERO;
        var sale = litros.add(merma);
        if (sale.compareTo(origen.cantidad()) > 0) {
            throw new IllegalStateException("La barrica '%s' tiene %s L y se quieren sacar %s L"
                    .formatted(origen.nombre(), texto(origen.cantidad()), texto(sale)));
        }

        // Primero el registro, para que los movimientos lleven su número.
        var operacion = guardar(tipo, origen.id(), origen.vinoId(), litros, merma, destinos, observaciones, tareaId);
        var referencia = "Operación #" + operacion.getId();
        var salida = new OrigenMovimiento(motivo, referencia, observaciones);
        barricaService.decrementarCantidad(origen.id(), litros, salida);
        if (merma.signum() > 0) {
            barricaService.decrementarCantidad(origen.id(), merma,
                    new OrigenMovimiento(MotivoMovimiento.MERMA, referencia, observaciones));
        }
        if (sale.compareTo(origen.cantidad()) == 0) {
            barricaService.vaciar(origen.id(), referencia); // ya está a 0: solo quita el vino, sin movimiento
        }
        for (var destino : destinos) {
            barricaService.recibir(destino.barricaId(), destino.litros(), origen.vinoId(), salida);
        }
        return OperacionResponse.from(operacion);
    }

    private OperacionBodega guardar(TipoOperacion tipo, Long origenId, Long vinoId, BigDecimal litros,
                                    BigDecimal merma, List<DestinoTrasiego> destinos, String observaciones,
                                    Long tareaId) {
        var operacion = new OperacionBodega();
        operacion.setTipo(tipo);
        operacion.setFecha(LocalDateTime.now());
        operacion.setUsuario(usuarioActual());
        operacion.setBarricaOrigenId(origenId);
        operacion.setVinoId(vinoId);
        operacion.setLitros(litros);
        operacion.setMermaLitros(merma);
        operacion.setObservaciones(observaciones);
        operacion.setTareaId(tareaId);
        destinos.forEach(d -> operacion.getDestinos().add(new DestinoOperacion(d.barricaId(), d.litros())));
        return repository.saveAndFlush(operacion);
    }

    @Override
    public List<OperacionResponse> buscarPorVino(Long vinoId) {
        return repository.findByVinoIdOrderByFechaDesc(vinoId).stream().map(OperacionResponse::from).toList();
    }

    @Override
    public Page<OperacionResponse> buscar(Long barricaId, Pageable pageable) {
        var ordenada = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), MAS_RECIENTE);
        var pagina = barricaId == null ? repository.findAll(ordenada) : repository.findByBarrica(barricaId, ordenada);
        return pagina.map(OperacionResponse::from);
    }

    private static String texto(BigDecimal litros) {
        return litros.stripTrailingZeros().toPlainString();
    }

    private static String usuarioActual() {
        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()
                || autenticacion instanceof AnonymousAuthenticationToken) {
            return USUARIO_SISTEMA;
        }
        var nombre = autenticacion.getName();
        return nombre.length() > 100 ? nombre.substring(0, 100) : nombre;
    }
}
