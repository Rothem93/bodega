package com.molinero.bodega.etiqueta.application;

import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsosService;
import com.molinero.bodega.etiqueta.*;
import com.molinero.bodega.etiqueta.domain.Etiqueta;
import com.molinero.bodega.etiqueta.infrastructure.persistence.EtiquetaRepository;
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
public class EtiquetaServiceImpl implements EtiquetaService {
    private final EtiquetaRepository etiquetaRepository;
    private final CodigoBarrasService codigos;
    private final CatalogoService catalogo;
    private final MovimientoService movimientos;
    private final UsosService usos;

    @Override public Page<EtiquetaResponse> findAll(Pageable p) { return etiquetaRepository.findAll(p).map(EtiquetaResponse::from); }
    @Override public EtiquetaResponse findById(Long id) { return EtiquetaResponse.from(entity(id)); }
    @Override public EtiquetaResponse findByCodigoBarras(String cb) {
        return EtiquetaResponse.from(etiquetaRepository.findByCodigoBarras(cb).orElseThrow(() -> new EntityNotFoundException("Etiqueta no encontrada con código de barras: " + cb)));
    }
    @Override @Transactional public EtiquetaResponse create(EtiquetaRequest r) {
        var nuevo = new Etiqueta(); map(nuevo, r);
        var guardado = registrar(etiquetaRepository.save(nuevo));
        apuntar(guardado, 0, OrigenMovimiento.de(MotivoMovimiento.ALTA));
        return EtiquetaResponse.from(guardado);
    }
    @Override @Transactional public EtiquetaResponse update(Long id, EtiquetaRequest r, Long version) {
        var actual = entity(id);
        VersionDesfasadaException.comprobar(version, actual.getVersion(), "La etiqueta '%s'".formatted(actual.getNombre()));
        int anterior = actual.getCantidad();
        map(actual, r);
        var guardado = registrar(etiquetaRepository.saveAndFlush(actual));
        apuntar(guardado, anterior, OrigenMovimiento.de(MotivoMovimiento.EDICION));
        return EtiquetaResponse.from(guardado);
    }
    @Override @Transactional public void delete(Long id) {
        var etiqueta = entity(id);
        usos.comprobarSinUsos(Referenciable.ETIQUETA, id, etiqueta.getNombre());  // botellas y tareas pendientes
        etiquetaRepository.delete(etiqueta); codigos.liberar(TipoCodigo.ETIQUETA, id);
    }
    @Override public List<EtiquetaResponse> findBajoUmbral() { return etiquetaRepository.findBajoUmbral().stream().map(EtiquetaResponse::from).toList(); }
    @Override @Transactional public void decrementarCantidad(Long id, int cantidad, OrigenMovimiento origen) {
        // Un valor negativo sumaría stock en vez de restarlo; las peticiones ya lo validan, esto protege las llamadas internas.
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + cantidad);
        var actual = entity(id); int anterior = actual.getCantidad(); int nuevo = anterior - cantidad;
        if (nuevo < 0) throw new IllegalStateException("Stock insuficiente de etiqueta '%s' (disponible: %d, solicitado: %d)".formatted(actual.getNombre(), anterior, cantidad));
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
    private void cambiar(Etiqueta entidad, int nuevo, OrigenMovimiento origen) {
        int anterior = entidad.getCantidad();
        entidad.setCantidad(nuevo);
        apuntar(etiquetaRepository.saveAndFlush(entidad), anterior, origen);
    }

    private void apuntar(Etiqueta entidad, int anterior, OrigenMovimiento origen) {
        movimientos.registrar(TipoStock.ETIQUETA, entidad.getId(), BigDecimal.valueOf(entidad.getCantidad() - anterior),
                BigDecimal.valueOf(entidad.getCantidad()), origen);
    }
    private Etiqueta entity(Long id) { return etiquetaRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Etiqueta no encontrada: " + id)); }
    private void map(Etiqueta e, EtiquetaRequest r) { e.setNombre(r.nombre()); e.setCantidad(r.cantidad()); e.setUmbralWarning(r.umbralWarning()); e.setPosicion(r.posicion()); catalogo.comprobarExiste(TipoCatalogo.ETIQUETA, r.tipoEtiquetaId()); e.setTipoEtiquetaId(r.tipoEtiquetaId()); e.setCodigoBarras(codigos.reservar(TipoCodigo.ETIQUETA, e.getId(), r.codigoBarras())); }

    /** Apunta el código de barras de la entidad ya guardada (y con id) en el registro común. */
    private Etiqueta registrar(Etiqueta entidad) {
        codigos.registrar(TipoCodigo.ETIQUETA, entidad.getId(), entidad.getCodigoBarras());
        return entidad;
    }
}
