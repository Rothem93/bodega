package com.molinero.bodega.material_auxiliar;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface MaterialAuxiliarService {
    Page<MaterialAuxiliarResponse> findAll(Pageable pageable);
    MaterialAuxiliarResponse findById(Long id);
    MaterialAuxiliarResponse findByCodigoBarras(String codigoBarras);
    MaterialAuxiliarResponse create(MaterialAuxiliarRequest request);
    MaterialAuxiliarResponse update(Long id, MaterialAuxiliarRequest request);
    void delete(Long id);
    List<MaterialAuxiliarResponse> findBajoUmbral();
    void decrementarCantidad(Long id, int cantidad);
}
