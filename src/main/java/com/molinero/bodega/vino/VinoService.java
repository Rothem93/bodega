package com.molinero.bodega.vino;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;

public interface VinoService {
    Page<VinoResponse> findAll(Pageable pageable);
    VinoResponse findById(Long id);
    /** Los vinos que existan de esos ids; los que no, se omiten. */
    List<VinoResponse> findAllById(Collection<Long> ids);
    VinoResponse findByCodigoBarras(String codigoBarras);
    VinoResponse create(VinoRequest request);
    VinoResponse update(Long id, VinoRequest request);
    void delete(Long id);
}
