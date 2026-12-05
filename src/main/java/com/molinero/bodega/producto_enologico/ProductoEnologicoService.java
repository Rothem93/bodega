package com.molinero.bodega.producto_enologico;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ProductoEnologicoService {
    Page<ProductoEnologicoResponse> findAll(Pageable pageable);
    ProductoEnologicoResponse findById(Long id);
    ProductoEnologicoResponse findByCodigoBarras(String codigoBarras);
    ProductoEnologicoResponse create(ProductoEnologicoRequest request);
    ProductoEnologicoResponse update(Long id, ProductoEnologicoRequest request);
    void delete(Long id);
    List<ProductoEnologicoResponse> findBajoUmbral();
    List<ProductoEnologicoResponse> findCaducados();
    List<ProductoEnologicoResponse> findProximosACaducar(int dias);
}
