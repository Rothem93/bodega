package com.molinero.bodega.botella;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;

public interface BotellaService {

    Page<BotellaResponse> findAll(Pageable pageable);

    BotellaResponse findById(Long id);

    /** Las botellas que existan de esos ids; las que no, se omiten. */
    List<BotellaResponse> findAllById(Collection<Long> ids);

    BotellaResponse findByCodigoBarras(String codigoBarras);

    BotellaResponse create(BotellaRequest request);

    BotellaResponse update(Long id, BotellaRequest request);

    void delete(Long id);

    void decrementarCantidad(Long id, int cantidad);

    void incrementarCantidad(Long id, int cantidad);
}
