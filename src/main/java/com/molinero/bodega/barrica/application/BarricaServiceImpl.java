package com.molinero.bodega.barrica.application;

import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaResponse;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.TipoRecipiente;
import com.molinero.bodega.barrica.domain.Barrica;
import com.molinero.bodega.barrica.infrastructure.persistence.BarricaRepository;
import com.molinero.bodega.vino.VinoService;
import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsosService;
import com.molinero.bodega.VersionDesfasadaException;
import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.MovimientoService;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.movimiento.TipoStock;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BarricaServiceImpl implements BarricaService {

    private final BarricaRepository barricaRepository;
    private final CodigoBarrasService codigos;
    private final CatalogoService catalogo;
    private final UsosService usos;
    private final VinoService vinoService;
    private final MovimientoService movimientos;

    @Override
    public Page<BarricaResponse> findAll(Pageable pageable) {
        return barricaRepository.findAll(pageable).map(BarricaResponse::from);
    }

    @Override
    public Page<BarricaResponse> findAll(Pageable pageable, TipoRecipiente tipo) {
        if (tipo == null) {
            return findAll(pageable);
        }
        return barricaRepository.findByTipoRecipiente(tipo, pageable).map(BarricaResponse::from);
    }

    @Override
    public BarricaResponse findById(Long id) {
        return BarricaResponse.from(findEntityById(id));
    }

    @Override
    public BarricaResponse findByCodigoBarras(String codigoBarras) {
        return BarricaResponse.from(barricaRepository.findByCodigoBarras(codigoBarras)
                .orElseThrow(() -> new EntityNotFoundException("Barrica no encontrada con código de barras: " + codigoBarras)));
    }

    @Override
    @Transactional
    public BarricaResponse create(BarricaRequest request) {
        var barrica = new Barrica();
        mapFromRequest(barrica, request);
        var guardada = registrar(barricaRepository.save(barrica));
        apuntar(guardada, BigDecimal.ZERO, OrigenMovimiento.de(MotivoMovimiento.ALTA));
        return BarricaResponse.from(guardada);
    }

    @Override
    @Transactional
    public BarricaResponse update(Long id, BarricaRequest request, Long version) {
        var barrica = findEntityById(id);
        VersionDesfasadaException.comprobar(version, barrica.getVersion(), "La barrica '%s'".formatted(barrica.getNombre()));
        var anterior = barrica.getCantidad();
        mapFromRequest(barrica, request);
        var guardada = registrar(barricaRepository.saveAndFlush(barrica));
        apuntar(guardada, anterior, OrigenMovimiento.de(MotivoMovimiento.EDICION));
        return BarricaResponse.from(guardada);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        var barrica = findEntityById(id);
        usos.comprobarSinUsos(Referenciable.BARRICA, id, barrica.getNombre());  // tareas pendientes
        barricaRepository.delete(barrica); codigos.liberar(TipoCodigo.BARRICA, id);
    }

    @Override
    public List<BarricaResponse> findBajoUmbral() {
        return barricaRepository.findBajoUmbral().stream().map(BarricaResponse::from).toList();
    }

    @Override
    public List<BarricaResponse> findByVinoId(Long vinoId) {
        return barricaRepository.findByVinoIdOrderByNombre(vinoId).stream().map(BarricaResponse::from).toList();
    }

    @Override
    @Transactional
    public void decrementarCantidad(Long id, BigDecimal litros, OrigenMovimiento origen) {
        // Un valor negativo sumaría stock en vez de restarlo; las peticiones ya lo validan, esto protege las llamadas internas.
        if (litros.signum() <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + litros);
        var barrica = findEntityById(id);
        BigDecimal nuevaCantidad = barrica.getCantidad().subtract(litros);
        if (nuevaCantidad.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException(
                    "La barrica '%s' no tiene suficiente cantidad (disponible: %s, solicitado: %s)"
                            .formatted(barrica.getNombre(), barrica.getCantidad(), litros));
        }
        cambiar(barrica, nuevaCantidad, origen);
    }

    @Override
    @Transactional
    public void fijarCantidad(Long id, BigDecimal litros, OrigenMovimiento origen) {
        if (litros.signum() < 0) throw new IllegalArgumentException("La cantidad no puede ser negativa: " + litros);
        var barrica = findEntityById(id);
        if (litros.compareTo(barrica.getCapacidad()) > 0) {
            throw new IllegalStateException("La cantidad (%s) excede la capacidad de la barrica (%s)"
                    .formatted(litros.stripTrailingZeros().toPlainString(), barrica.getCapacidad().stripTrailingZeros().toPlainString()));
        }
        if (litros.signum() > 0 && barrica.getVinoId() == null) {
            throw new IllegalStateException("La barrica '%s' no tiene vino: para meter vino usa una tarea de llenado"
                    .formatted(barrica.getNombre()));
        }
        cambiar(barrica, litros, origen);
    }

    @Override
    @Transactional
    public void vaciar(Long id, String referencia) {
        var barrica = findEntityById(id);
        barrica.setFechaVaciado(LocalDateTime.now());
        barrica.setVinoId(null);
        cambiar(barrica, BigDecimal.ZERO, OrigenMovimiento.de(MotivoMovimiento.VACIADO, referencia));
    }

    @Override
    @Transactional
    public void llenar(Long id, BigDecimal cantidad, Long vinoId, String referencia) {
        var barrica = findEntityById(id);
        var vino = vinoService.findById(vinoId); // EntityNotFoundException (404) si no existe
        // Rellenar con el mismo vino se permite; mezclar dos vinos no.
        if (barrica.getVinoId() != null && !barrica.getVinoId().equals(vinoId)
                && barrica.getCantidad().compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalStateException("La barrica '%s' contiene otro vino; hay que vaciarla antes de llenarla con '%s'"
                    .formatted(barrica.getNombre(), vino.nombre()));
        }
        if (cantidad.compareTo(barrica.getCapacidad()) > 0) {
            throw new IllegalStateException(
                    "La cantidad a llenar (%s) excede la capacidad de la barrica (%s)"
                            .formatted(cantidad, barrica.getCapacidad()));
        }
        // Completar una barrica que ya tiene ese vino no reinicia la crianza ni cuenta como un uso más.
        if (barrica.getCantidad().signum() == 0) empezarLlenado(barrica);
        barrica.setVinoId(vinoId);
        cambiar(barrica, cantidad, OrigenMovimiento.de(MotivoMovimiento.LLENADO, referencia));
    }

    @Override
    @Transactional
    public void recibir(Long id, BigDecimal litros, Long vinoId, OrigenMovimiento origen) {
        if (litros.signum() <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + litros);
        var barrica = findEntityById(id);
        var vacia = barrica.getCantidad().signum() == 0;
        if (!vacia && !vinoId.equals(barrica.getVinoId())) {
            throw new IllegalStateException("La barrica '%s' contiene otro vino; hay que vaciarla antes de meter este"
                    .formatted(barrica.getNombre()));
        }
        var nueva = barrica.getCantidad().add(litros);
        if (nueva.compareTo(barrica.getCapacidad()) > 0) {
            throw new IllegalStateException("En la barrica '%s' caben %s L más y se quieren meter %s L"
                    .formatted(barrica.getNombre(), texto(barrica.getCapacidad().subtract(barrica.getCantidad())), texto(litros)));
        }
        if (vacia) {
            vinoService.findById(vinoId); // EntityNotFoundException (404) si no existe
            barrica.setVinoId(vinoId);
            empezarLlenado(barrica);
        }
        cambiar(barrica, nueva, origen);
    }

    /** Llenar una barrica vacía: empieza la crianza y suma un uso. */
    private static void empezarLlenado(Barrica barrica) {
        barrica.setFechaLlenado(LocalDateTime.now());
        barrica.setUsos(barrica.getUsos() + 1);
    }

    private static String texto(BigDecimal litros) {
        return litros.stripTrailingZeros().toPlainString();
    }

    @Override
    @Transactional
    public void limpiar(Long id, String referencia) {
        var barrica = findEntityById(id);
        barrica.setFechaVaciado(LocalDateTime.now());
        barrica.setGraduacion(null);
        barrica.setVinoId(null);
        cambiar(barrica, BigDecimal.ZERO, OrigenMovimiento.de(MotivoMovimiento.LIMPIEZA, referencia));
    }

    /** Cambia los litros, guarda (falla con 409 si otra operación la cambió a la vez) y apunta el movimiento. */
    private void cambiar(Barrica barrica, BigDecimal nueva, OrigenMovimiento origen) {
        var anterior = barrica.getCantidad();
        barrica.setCantidad(nueva);
        apuntar(barricaRepository.saveAndFlush(barrica), anterior, origen);
    }

    private void apuntar(Barrica barrica, BigDecimal anterior, OrigenMovimiento origen) {
        movimientos.registrar(TipoStock.BARRICA, barrica.getId(), barrica.getCantidad().subtract(anterior),
                barrica.getCantidad(), origen);
    }

    private Barrica findEntityById(Long id) {
        return barricaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Barrica no encontrada: " + id));
    }

    private void mapFromRequest(Barrica barrica, BarricaRequest request) {
        if (request.cantidad().compareTo(request.capacidad()) > 0) {
            throw new IllegalStateException("La cantidad (%s) excede la capacidad de la barrica (%s)"
                    .formatted(request.cantidad(), request.capacidad()));
        }
        // Sin tipo en la petición (la app móvil antigua no lo envía) se conserva el de la ficha: BARRICA si es nueva.
        var tipo = request.tipoRecipiente() != null ? request.tipoRecipiente() : barrica.getTipoRecipiente();
        if (tipo != TipoRecipiente.BARRICA && request.tipoBarricaId() != null) {
            throw new IllegalStateException("El tipo de barrica solo se indica en las barricas, no en un %s"
                    .formatted(tipo.texto().toLowerCase()));
        }
        barrica.setTipoRecipiente(tipo);
        barrica.setNombre(request.nombre());
        barrica.setCapacidad(request.capacidad());
        barrica.setCantidad(request.cantidad());
        barrica.setFechaLlenado(request.fechaLlenado());
        barrica.setFechaVaciado(request.fechaVaciado());
        barrica.setGraduacion(request.graduacion());
        barrica.setUmbralWarning(request.umbralWarning());
        catalogo.comprobarExiste(TipoCatalogo.BARRICA, request.tipoBarricaId()); barrica.setTipoBarricaId(request.tipoBarricaId());
        if (request.vinoId() != null) {
            vinoService.findById(request.vinoId()); // EntityNotFoundException (404) si no existe
        }
        barrica.setVinoId(request.vinoId());
        barrica.setTostado(request.tostado());
        barrica.setAnioBarrica(request.anioBarrica());
        // Sin usos en la petición (app antigua) se conservan los contados.
        if (request.usos() != null) barrica.setUsos(request.usos());
        barrica.setZona(vacioANulo(request.zona()));
        barrica.setFila(vacioANulo(request.fila()));
        barrica.setAltura(vacioANulo(request.altura()));
        barrica.setCodigoBarras(codigos.reservar(TipoCodigo.BARRICA, barrica.getId(), request.codigoBarras()));
    }

    private static String vacioANulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    /** Apunta el código de barras de la entidad ya guardada (y con id) en el registro común. */
    private Barrica registrar(Barrica entidad) {
        codigos.registrar(TipoCodigo.BARRICA, entidad.getId(), entidad.getCodigoBarras());
        return entidad;
    }
}
