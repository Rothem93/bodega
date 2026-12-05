package com.molinero.bodega.canula;

import com.molinero.bodega.movimiento.OrigenMovimiento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface CanulaService {
    Page<CanulaResponse> findAll(Pageable pageable);
    CanulaResponse findById(Long id);
    CanulaResponse findByCodigoBarras(String codigoBarras);
    CanulaResponse create(CanulaRequest request);
    /** {@code version}: la que tenía la ficha al abrir el formulario (cabecera If-Match); 409 si ya no es la actual. */
    CanulaResponse update(Long id, CanulaRequest request, Long version);

    default CanulaResponse update(Long id, CanulaRequest request) {
        return update(id, request, null);
    }
    void delete(Long id);
    List<CanulaResponse> findBajoUmbral();

    /** Resta stock y apunta el movimiento; 409 si no hay bastante. */
    void decrementarCantidad(Long id, int cantidad, OrigenMovimiento origen);

    /** Suma stock y apunta el movimiento. */
    void incrementarCantidad(Long id, int cantidad, OrigenMovimiento origen);

    /** Fija el stock (recuento) y apunta la diferencia como movimiento. */
    void fijarCantidad(Long id, int cantidad, OrigenMovimiento origen);
}
