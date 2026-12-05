package com.molinero.bodega.venta;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface VentaService {
    Page<VentaResponse> findAll(Pageable pageable);
    VentaResponse findById(Long id);
    VentaResponse create(VentaRequest request);
    void delete(Long id);
}
