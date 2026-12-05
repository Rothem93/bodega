package com.molinero.bodega.canula;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface CanulaService {
    Page<CanulaResponse> findAll(Pageable pageable);
    CanulaResponse findById(Long id);
    CanulaResponse findByCodigoBarras(String codigoBarras);
    CanulaResponse create(CanulaRequest request);
    CanulaResponse update(Long id, CanulaRequest request);
    void delete(Long id);
    List<CanulaResponse> findBajoUmbral();
    void decrementarCantidad(Long id, int cantidad);
}
