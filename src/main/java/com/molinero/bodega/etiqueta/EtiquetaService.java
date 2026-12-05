package com.molinero.bodega.etiqueta;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface EtiquetaService {
    Page<EtiquetaResponse> findAll(Pageable pageable);
    EtiquetaResponse findById(Long id);
    EtiquetaResponse findByCodigoBarras(String codigoBarras);
    EtiquetaResponse create(EtiquetaRequest request);
    EtiquetaResponse update(Long id, EtiquetaRequest request);
    void delete(Long id);
    List<EtiquetaResponse> findBajoUmbral();
    void decrementarCantidad(Long id, int cantidad);
}
