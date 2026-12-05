package com.molinero.bodega.producto_enologico.application;

import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.producto_enologico.*;
import com.molinero.bodega.producto_enologico.domain.ProductoEnologico;
import com.molinero.bodega.producto_enologico.infrastructure.persistence.ProductoEnologicoRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service @RequiredArgsConstructor
public class ProductoEnologicoServiceImpl implements ProductoEnologicoService {
    private final ProductoEnologicoRepository repository;
    private final CodigoBarrasService codigos;
    private final CatalogoService catalogo;

    @Override public Page<ProductoEnologicoResponse> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(ProductoEnologicoResponse::from);
    }
    @Override public ProductoEnologicoResponse findById(Long id) { return ProductoEnologicoResponse.from(entity(id)); }
    @Override public ProductoEnologicoResponse findByCodigoBarras(String cb) {
        return ProductoEnologicoResponse.from(repository.findByCodigoBarras(cb)
                .orElseThrow(() -> new EntityNotFoundException("Producto enológico no encontrado con código de barras: " + cb)));
    }
    @Override @Transactional public ProductoEnologicoResponse create(ProductoEnologicoRequest r) {
        var p = new ProductoEnologico(); map(p, r); return ProductoEnologicoResponse.from(registrar(repository.save(p)));
    }
    @Override @Transactional public ProductoEnologicoResponse update(Long id, ProductoEnologicoRequest r) {
        var p = entity(id); map(p, r); return ProductoEnologicoResponse.from(registrar(repository.save(p)));
    }
    @Override @Transactional public void delete(Long id) {
        if (!repository.existsById(id)) throw new EntityNotFoundException("Producto enológico no encontrado: " + id);
        repository.deleteById(id); codigos.liberar(TipoCodigo.PRODUCTO_ENOLOGICO, id);
    }
    @Override public List<ProductoEnologicoResponse> findBajoUmbral() {
        return repository.findBajoUmbral().stream().map(ProductoEnologicoResponse::from).toList();
    }
    @Override public List<ProductoEnologicoResponse> findCaducados() {
        return repository.findCaducados(LocalDate.now()).stream().map(ProductoEnologicoResponse::from).toList();
    }
    @Override public List<ProductoEnologicoResponse> findProximosACaducar(int dias) {
        var hoy = LocalDate.now();
        return repository.findProximosACaducar(hoy, hoy.plusDays(dias)).stream().map(ProductoEnologicoResponse::from).toList();
    }

    private ProductoEnologico entity(Long id) {
        return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Producto enológico no encontrado: " + id));
    }
    private void map(ProductoEnologico p, ProductoEnologicoRequest r) {
        p.setNombre(r.nombre()); p.setCantidad(r.cantidad()); p.setFechaCaducidad(r.fechaCaducidad());
        p.setUmbralWarning(r.umbralWarning()); catalogo.comprobarExiste(TipoCatalogo.PRODUCTO_ENOLOGICO, r.tipoProductoEnologicoId()); p.setTipoProductoEnologicoId(r.tipoProductoEnologicoId());
        p.setCodigoBarras(codigos.reservar(TipoCodigo.PRODUCTO_ENOLOGICO, p.getId(), r.codigoBarras()));
    }

    /** Apunta el código de barras de la entidad ya guardada (y con id) en el registro común. */
    private ProductoEnologico registrar(ProductoEnologico entidad) {
        codigos.registrar(TipoCodigo.PRODUCTO_ENOLOGICO, entidad.getId(), entidad.getCodigoBarras());
        return entidad;
    }
}
