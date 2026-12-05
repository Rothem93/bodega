package com.molinero.bodega.corcho.application;

import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsosService;
import com.molinero.bodega.corcho.*;
import com.molinero.bodega.corcho.domain.Corcho;
import com.molinero.bodega.corcho.infrastructure.persistence.CorchoRepository;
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
import java.util.List;

@Service @RequiredArgsConstructor
public class CorchoServiceImpl implements CorchoService {
    private final CorchoRepository corchoRepository;
    private final CodigoBarrasService codigos;
    private final CatalogoService catalogo;
    private final MovimientoService movimientos;
    private final UsosService usos;

    @Override public Page<CorchoResponse> findAll(Pageable pageable) {
        return corchoRepository.findAll(pageable).map(CorchoResponse::from);
    }
    @Override public CorchoResponse findById(Long id) { return CorchoResponse.from(entity(id)); }
    @Override public CorchoResponse findByCodigoBarras(String cb) {
        return CorchoResponse.from(corchoRepository.findByCodigoBarras(cb)
                .orElseThrow(() -> new EntityNotFoundException("Corcho no encontrado con código de barras: " + cb)));
    }
    @Override @Transactional public CorchoResponse create(CorchoRequest r) {
        var nuevo = new Corcho(); map(nuevo, r);
        var guardado = registrar(corchoRepository.save(nuevo));
        apuntar(guardado, 0, OrigenMovimiento.de(MotivoMovimiento.ALTA));
        return CorchoResponse.from(guardado);
    }
    @Override @Transactional public CorchoResponse update(Long id, CorchoRequest r, Long version) {
        var actual = entity(id);
        VersionDesfasadaException.comprobar(version, actual.getVersion(), "El corcho '%s'".formatted(actual.getNombre()));
        int anterior = actual.getCantidad();
        map(actual, r);
        var guardado = registrar(corchoRepository.saveAndFlush(actual));
        apuntar(guardado, anterior, OrigenMovimiento.de(MotivoMovimiento.EDICION));
        return CorchoResponse.from(guardado);
    }
    @Override @Transactional public void delete(Long id) {
        var corcho = entity(id);
        usos.comprobarSinUsos(Referenciable.CORCHO, id, corcho.getNombre());  // tareas pendientes
        corchoRepository.delete(corcho); codigos.liberar(TipoCodigo.CORCHO, id);
    }
    @Override public List<CorchoResponse> findBajoUmbral() {
        return corchoRepository.findBajoUmbral().stream().map(CorchoResponse::from).toList();
    }
    @Override @Transactional public void decrementarCantidad(Long id, int cantidad, OrigenMovimiento origen) {
        // Un valor negativo sumaría stock en vez de restarlo; las peticiones ya lo validan, esto protege las llamadas internas.
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + cantidad);
        var actual = entity(id); int anterior = actual.getCantidad(); int nuevo = anterior - cantidad;
        if (nuevo < 0) throw new IllegalStateException("Stock insuficiente de corcho '%s' (disponible: %d, solicitado: %d)".formatted(actual.getNombre(), anterior, cantidad));
        cambiar(actual, nuevo, origen);
    }
    @Override @Transactional public void incrementarCantidad(Long id, int cantidad, OrigenMovimiento origen) {
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + cantidad);
        var actual = entity(id);
        cambiar(actual, actual.getCantidad() + cantidad, origen);
    }
    @Override @Transactional public void fijarCantidad(Long id, int cantidad, OrigenMovimiento origen) {
        if (cantidad < 0) throw new IllegalArgumentException("La cantidad no puede ser negativa: " + cantidad);
        cambiar(entity(id), cantidad, origen);
    }

    /** Cambia el stock, guarda (falla con 409 si otra operación lo cambió a la vez) y apunta el movimiento. */
    private void cambiar(Corcho entidad, int nuevo, OrigenMovimiento origen) {
        int anterior = entidad.getCantidad();
        entidad.setCantidad(nuevo);
        apuntar(corchoRepository.saveAndFlush(entidad), anterior, origen);
    }

    private void apuntar(Corcho entidad, int anterior, OrigenMovimiento origen) {
        movimientos.registrar(TipoStock.CORCHO, entidad.getId(), BigDecimal.valueOf(entidad.getCantidad() - anterior),
                BigDecimal.valueOf(entidad.getCantidad()), origen);
    }
    private Corcho entity(Long id) { return corchoRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Corcho no encontrado: " + id)); }
    private void map(Corcho c, CorchoRequest r) { c.setNombre(r.nombre()); c.setCantidad(r.cantidad()); c.setUmbralWarning(r.umbralWarning()); catalogo.comprobarExiste(TipoCatalogo.CORCHO, r.tipoCorchoId()); c.setTipoCorchoId(r.tipoCorchoId()); c.setCodigoBarras(codigos.reservar(TipoCodigo.CORCHO, c.getId(), r.codigoBarras())); }

    /** Apunta el código de barras de la entidad ya guardada (y con id) en el registro común. */
    private Corcho registrar(Corcho entidad) {
        codigos.registrar(TipoCodigo.CORCHO, entidad.getId(), entidad.getCodigoBarras());
        return entidad;
    }
}
