package com.molinero.bodega.botella;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BotellaService {

    Page<BotellaResponse> findAll(Pageable pageable);

    BotellaResponse findById(Long id);

    BotellaResponse findByCodigoBarras(String codigoBarras);

    BotellaResponse create(BotellaRequest request);

    BotellaResponse update(Long id, BotellaRequest request);

    void delete(Long id);

    void decrementarCantidad(Long id, int cantidad);

    void incrementarCantidad(Long id, int cantidad);
}
