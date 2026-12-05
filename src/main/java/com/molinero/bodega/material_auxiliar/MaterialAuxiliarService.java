package com.molinero.bodega.material_auxiliar;

import com.molinero.bodega.movimiento.OrigenMovimiento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface MaterialAuxiliarService {
    Page<MaterialAuxiliarResponse> findAll(Pageable pageable);
    MaterialAuxiliarResponse findById(Long id);
    MaterialAuxiliarResponse findByCodigoBarras(String codigoBarras);
    MaterialAuxiliarResponse create(MaterialAuxiliarRequest request);
    /** {@code version}: la que tenía la ficha al abrir el formulario (cabecera If-Match); 409 si ya no es la actual. */
    MaterialAuxiliarResponse update(Long id, MaterialAuxiliarRequest request, Long version);

    default MaterialAuxiliarResponse update(Long id, MaterialAuxiliarRequest request) {
        return update(id, request, null);
    }
    void delete(Long id);
    List<MaterialAuxiliarResponse> findBajoUmbral();

    /** Resta stock y apunta el movimiento; 409 si no hay bastante. */
    void decrementarCantidad(Long id, int cantidad, OrigenMovimiento origen);

    /** Suma stock y apunta el movimiento. */
    void incrementarCantidad(Long id, int cantidad, OrigenMovimiento origen);

    /** Fija el stock (recuento) y apunta la diferencia como movimiento. */
    void fijarCantidad(Long id, int cantidad, OrigenMovimiento origen);
}
