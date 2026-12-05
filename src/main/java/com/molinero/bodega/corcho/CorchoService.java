package com.molinero.bodega.corcho;

import com.molinero.bodega.movimiento.OrigenMovimiento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CorchoService {
    Page<CorchoResponse> findAll(Pageable pageable);
    CorchoResponse findById(Long id);
    CorchoResponse findByCodigoBarras(String codigoBarras);
    CorchoResponse create(CorchoRequest request);
    /** {@code version}: la que tenía la ficha al abrir el formulario (cabecera If-Match); 409 si ya no es la actual. */
    CorchoResponse update(Long id, CorchoRequest request, Long version);

    default CorchoResponse update(Long id, CorchoRequest request) {
        return update(id, request, null);
    }
    void delete(Long id);
    List<CorchoResponse> findBajoUmbral();

    /** Resta stock y apunta el movimiento; 409 si no hay bastante. */
    void decrementarCantidad(Long id, int cantidad, OrigenMovimiento origen);

    /** Suma stock y apunta el movimiento. */
    void incrementarCantidad(Long id, int cantidad, OrigenMovimiento origen);

    /** Fija el stock (recuento) y apunta la diferencia como movimiento. */
    void fijarCantidad(Long id, int cantidad, OrigenMovimiento origen);
}
