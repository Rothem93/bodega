package com.molinero.bodega.vino;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface VinoService {
    Page<VinoResponse> findAll(Pageable pageable);
    VinoResponse findById(Long id);
    VinoResponse findByCodigoBarras(String codigoBarras);
    VinoResponse create(VinoRequest request);
    VinoResponse update(Long id, VinoRequest request);
    void delete(Long id);
}
