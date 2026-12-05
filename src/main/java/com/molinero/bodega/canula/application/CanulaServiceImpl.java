package com.molinero.bodega.canula.application;

import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsosService;
import com.molinero.bodega.canula.*;
import com.molinero.bodega.canula.domain.Canula;
import com.molinero.bodega.canula.infrastructure.persistence.CanulaRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service @RequiredArgsConstructor
public class CanulaServiceImpl implements CanulaService {
    private final CanulaRepository canulaRepository;
    private final CodigoBarrasService codigos;
    private final CatalogoService catalogo;
    private final UsosService usos;

    @Override public Page<CanulaResponse> findAll(Pageable p) { return canulaRepository.findAll(p).map(CanulaResponse::from); }
    @Override public CanulaResponse findById(Long id) { return CanulaResponse.from(entity(id)); }
    @Override public CanulaResponse findByCodigoBarras(String cb) {
        return CanulaResponse.from(canulaRepository.findByCodigoBarras(cb).orElseThrow(() -> new EntityNotFoundException("Cánula no encontrada con código de barras: " + cb)));
    }
    @Override @Transactional public CanulaResponse create(CanulaRequest r) { var c = new Canula(); map(c, r); return CanulaResponse.from(registrar(canulaRepository.save(c))); }
    @Override @Transactional public CanulaResponse update(Long id, CanulaRequest r) { var c = entity(id); map(c, r); return CanulaResponse.from(registrar(canulaRepository.save(c))); }
    @Override @Transactional public void delete(Long id) {
        var canula = entity(id);
        usos.comprobarSinUsos(Referenciable.CANULA, id, canula.getNombre());  // tareas pendientes
        canulaRepository.delete(canula); codigos.liberar(TipoCodigo.CANULA, id);
    }
    @Override public List<CanulaResponse> findBajoUmbral() { return canulaRepository.findBajoUmbral().stream().map(CanulaResponse::from).toList(); }
    @Override @Transactional public void decrementarCantidad(Long id, int cantidad) {
        // Un valor negativo sumaría stock en vez de restarlo; las peticiones ya lo validan, esto protege las llamadas internas.
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + cantidad);
        var c = entity(id); int n = c.getCantidad() - cantidad;
        if (n < 0) throw new IllegalStateException("Stock insuficiente de cánula '%s' (disponible: %d, solicitado: %d)".formatted(c.getNombre(), c.getCantidad(), cantidad));
        c.setCantidad(n); canulaRepository.save(c);
    }
    private Canula entity(Long id) { return canulaRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Cánula no encontrada: " + id)); }
    private void map(Canula c, CanulaRequest r) { c.setNombre(r.nombre()); c.setCantidad(r.cantidad()); c.setUmbralWarning(r.umbralWarning()); catalogo.comprobarExiste(TipoCatalogo.CANULA, r.tipoCanulaId()); c.setTipoCanulaId(r.tipoCanulaId()); c.setCodigoBarras(codigos.reservar(TipoCodigo.CANULA, c.getId(), r.codigoBarras())); }

    /** Apunta el código de barras de la entidad ya guardada (y con id) en el registro común. */
    private Canula registrar(Canula entidad) {
        codigos.registrar(TipoCodigo.CANULA, entidad.getId(), entidad.getCodigoBarras());
        return entidad;
    }
}
