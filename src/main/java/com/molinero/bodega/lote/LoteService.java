package com.molinero.bodega.lote;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LoteService {
    Page<LoteResponse> findAll(Pageable pageable);
    LoteResponse findById(Long id);
    LoteResponse findByCodigo(String codigo);
    LoteResponse findByCodigoBarras(String codigoBarras);
    LoteResponse create(LoteRequest request);
    LoteResponse update(Long id, LoteRequest request);
    void delete(Long id);
}
