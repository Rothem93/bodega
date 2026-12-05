package com.molinero.bodega.material_auxiliar.application;

import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.material_auxiliar.*;
import com.molinero.bodega.material_auxiliar.domain.MaterialAuxiliar;
import com.molinero.bodega.material_auxiliar.infrastructure.persistence.MaterialAuxiliarRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service @RequiredArgsConstructor
public class MaterialAuxiliarServiceImpl implements MaterialAuxiliarService {
    private final MaterialAuxiliarRepository repository;
    private final CodigoBarrasService codigos;
    private final CatalogoService catalogo;

    @Override public Page<MaterialAuxiliarResponse> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(MaterialAuxiliarResponse::from);
    }
    @Override public MaterialAuxiliarResponse findById(Long id) { return MaterialAuxiliarResponse.from(entity(id)); }
    @Override public MaterialAuxiliarResponse findByCodigoBarras(String cb) {
        return MaterialAuxiliarResponse.from(repository.findByCodigoBarras(cb)
                .orElseThrow(() -> new EntityNotFoundException("Material auxiliar no encontrado con código de barras: " + cb)));
    }
    @Override @Transactional public MaterialAuxiliarResponse create(MaterialAuxiliarRequest r) {
        var m = new MaterialAuxiliar(); map(m, r); return MaterialAuxiliarResponse.from(registrar(repository.save(m)));
    }
    @Override @Transactional public MaterialAuxiliarResponse update(Long id, MaterialAuxiliarRequest r) {
        var m = entity(id); map(m, r); return MaterialAuxiliarResponse.from(registrar(repository.save(m)));
    }
    @Override @Transactional public void delete(Long id) {
        if (!repository.existsById(id)) throw new EntityNotFoundException("Material auxiliar no encontrado: " + id);
        repository.deleteById(id); codigos.liberar(TipoCodigo.MATERIAL_AUXILIAR, id);
    }
    @Override public List<MaterialAuxiliarResponse> findBajoUmbral() {
        return repository.findBajoUmbral().stream().map(MaterialAuxiliarResponse::from).toList();
    }
    @Override @Transactional public void decrementarCantidad(Long id, int cantidad) {
        // Un valor negativo sumaría stock en vez de restarlo; las peticiones ya lo validan, esto protege las llamadas internas.
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + cantidad);
        var m = entity(id); int nuevo = m.getCantidad() - cantidad;
        if (nuevo < 0) throw new IllegalStateException("Stock insuficiente de material auxiliar '%s' (disponible: %d, solicitado: %d)".formatted(m.getNombre(), m.getCantidad(), cantidad));
        m.setCantidad(nuevo); repository.save(m);
    }

    private MaterialAuxiliar entity(Long id) {
        return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Material auxiliar no encontrado: " + id));
    }
    private void map(MaterialAuxiliar m, MaterialAuxiliarRequest r) {
        m.setNombre(r.nombre()); m.setCantidad(r.cantidad()); m.setUmbralWarning(r.umbralWarning());
        catalogo.comprobarExiste(TipoCatalogo.MATERIAL_AUXILIAR, r.tipoMaterialAuxiliarId()); m.setTipoMaterialAuxiliarId(r.tipoMaterialAuxiliarId()); m.setCodigoBarras(codigos.reservar(TipoCodigo.MATERIAL_AUXILIAR, m.getId(), r.codigoBarras()));
    }

    /** Apunta el código de barras de la entidad ya guardada (y con id) en el registro común. */
    private MaterialAuxiliar registrar(MaterialAuxiliar entidad) {
        codigos.registrar(TipoCodigo.MATERIAL_AUXILIAR, entidad.getId(), entidad.getCodigoBarras());
        return entidad;
    }
}
