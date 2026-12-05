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
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service @RequiredArgsConstructor
public class EtiquetaServiceImpl implements EtiquetaService {
    private final EtiquetaRepository etiquetaRepository;
    private final CodigoBarrasService codigos;
    private final CatalogoService catalogo;
    private final UsosService usos;

    @Override public Page<EtiquetaResponse> findAll(Pageable p) { return etiquetaRepository.findAll(p).map(EtiquetaResponse::from); }
    @Override public EtiquetaResponse findById(Long id) { return EtiquetaResponse.from(entity(id)); }
    @Override public EtiquetaResponse findByCodigoBarras(String cb) {
        return EtiquetaResponse.from(etiquetaRepository.findByCodigoBarras(cb).orElseThrow(() -> new EntityNotFoundException("Etiqueta no encontrada con código de barras: " + cb)));
    }
    @Override @Transactional public EtiquetaResponse create(EtiquetaRequest r) { var e = new Etiqueta(); map(e, r); return EtiquetaResponse.from(registrar(etiquetaRepository.save(e))); }
    @Override @Transactional public EtiquetaResponse update(Long id, EtiquetaRequest r) { var e = entity(id); map(e, r); return EtiquetaResponse.from(registrar(etiquetaRepository.save(e))); }
    @Override @Transactional public void delete(Long id) {
        var etiqueta = entity(id);
        usos.comprobarSinUsos(Referenciable.ETIQUETA, id, etiqueta.getNombre());  // botellas y tareas pendientes
        etiquetaRepository.delete(etiqueta); codigos.liberar(TipoCodigo.ETIQUETA, id);
    }
    @Override public List<EtiquetaResponse> findBajoUmbral() { return etiquetaRepository.findBajoUmbral().stream().map(EtiquetaResponse::from).toList(); }
    @Override @Transactional public void decrementarCantidad(Long id, int cantidad) {
        // Un valor negativo sumaría stock en vez de restarlo; las peticiones ya lo validan, esto protege las llamadas internas.
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + cantidad);
        var e = entity(id); int n = e.getCantidad() - cantidad;
        if (n < 0) throw new IllegalStateException("Stock insuficiente de etiqueta '%s' (disponible: %d, solicitado: %d)".formatted(e.getNombre(), e.getCantidad(), cantidad));
        e.setCantidad(n); etiquetaRepository.save(e);
    }
    private Etiqueta entity(Long id) { return etiquetaRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Etiqueta no encontrada: " + id)); }
    private void map(Etiqueta e, EtiquetaRequest r) { e.setNombre(r.nombre()); e.setCantidad(r.cantidad()); e.setUmbralWarning(r.umbralWarning()); e.setPosicion(r.posicion()); catalogo.comprobarExiste(TipoCatalogo.ETIQUETA, r.tipoEtiquetaId()); e.setTipoEtiquetaId(r.tipoEtiquetaId()); e.setCodigoBarras(codigos.reservar(TipoCodigo.ETIQUETA, e.getId(), r.codigoBarras())); }

    /** Apunta el código de barras de la entidad ya guardada (y con id) en el registro común. */
    private Etiqueta registrar(Etiqueta entidad) {
        codigos.registrar(TipoCodigo.ETIQUETA, entidad.getId(), entidad.getCodigoBarras());
        return entidad;
    }
}
