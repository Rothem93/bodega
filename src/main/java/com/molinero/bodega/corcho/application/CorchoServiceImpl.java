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
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service @RequiredArgsConstructor
public class CorchoServiceImpl implements CorchoService {
    private final CorchoRepository corchoRepository;
    private final CodigoBarrasService codigos;
    private final CatalogoService catalogo;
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
        var c = new Corcho(); map(c, r); return CorchoResponse.from(registrar(corchoRepository.save(c)));
    }
    @Override @Transactional public CorchoResponse update(Long id, CorchoRequest r) {
        var c = entity(id); map(c, r); return CorchoResponse.from(registrar(corchoRepository.save(c)));
    }
    @Override @Transactional public void delete(Long id) {
        var corcho = entity(id);
        usos.comprobarSinUsos(Referenciable.CORCHO, id, corcho.getNombre());  // tareas pendientes
        corchoRepository.delete(corcho); codigos.liberar(TipoCodigo.CORCHO, id);
    }
    @Override public List<CorchoResponse> findBajoUmbral() {
        return corchoRepository.findBajoUmbral().stream().map(CorchoResponse::from).toList();
    }
    @Override @Transactional public void decrementarCantidad(Long id, int cantidad) {
        // Un valor negativo sumaría stock en vez de restarlo; las peticiones ya lo validan, esto protege las llamadas internas.
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + cantidad);
        var c = entity(id); int nuevo = c.getCantidad() - cantidad;
        if (nuevo < 0) throw new IllegalStateException("Stock insuficiente de corcho '%s' (disponible: %d, solicitado: %d)".formatted(c.getNombre(), c.getCantidad(), cantidad));
        c.setCantidad(nuevo); corchoRepository.save(c);
    }
    private Corcho entity(Long id) { return corchoRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Corcho no encontrado: " + id)); }
    private void map(Corcho c, CorchoRequest r) { c.setNombre(r.nombre()); c.setCantidad(r.cantidad()); c.setUmbralWarning(r.umbralWarning()); catalogo.comprobarExiste(TipoCatalogo.CORCHO, r.tipoCorchoId()); c.setTipoCorchoId(r.tipoCorchoId()); c.setCodigoBarras(codigos.reservar(TipoCodigo.CORCHO, c.getId(), r.codigoBarras())); }

    /** Apunta el código de barras de la entidad ya guardada (y con id) en el registro común. */
    private Corcho registrar(Corcho entidad) {
        codigos.registrar(TipoCodigo.CORCHO, entidad.getId(), entidad.getCodigoBarras());
        return entidad;
    }
}
