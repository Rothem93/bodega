package com.molinero.bodega.corcho;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CorchoService {
    Page<CorchoResponse> findAll(Pageable pageable);
    CorchoResponse findById(Long id);
    CorchoResponse findByCodigoBarras(String codigoBarras);
    CorchoResponse create(CorchoRequest request);
    CorchoResponse update(Long id, CorchoRequest request);
    void delete(Long id);
    List<CorchoResponse> findBajoUmbral();
    void decrementarCantidad(Long id, int cantidad);
}
