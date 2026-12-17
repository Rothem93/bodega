package com.molinero.bodega.producto_enologico;

import com.molinero.bodega.movimiento.OrigenMovimiento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

public interface ProductoEnologicoService {
    Page<ProductoEnologicoResponse> findAll(Pageable pageable);
    ProductoEnologicoResponse findById(Long id);
    ProductoEnologicoResponse findByCodigoBarras(String codigoBarras);
    ProductoEnologicoResponse create(ProductoEnologicoRequest request);
    /** {@code version}: la que tenía la ficha al abrir el formulario (cabecera If-Match); 409 si ya no es la actual. */
    ProductoEnologicoResponse update(Long id, ProductoEnologicoRequest request, Long version);

    default ProductoEnologicoResponse update(Long id, ProductoEnologicoRequest request) {
        return update(id, request, null);
    }
    void delete(Long id);
    List<ProductoEnologicoResponse> findBajoUmbral();
    List<ProductoEnologicoResponse> findCaducados();
    List<ProductoEnologicoResponse> findProximosACaducar(int dias);

    /** Resta stock y apunta el movimiento; 409 si no hay bastante. */
    void decrementarCantidad(Long id, BigDecimal cantidad, OrigenMovimiento origen);

    /** Suma stock y apunta el movimiento. */
    void incrementarCantidad(Long id, BigDecimal cantidad, OrigenMovimiento origen);

    /** Fija el stock (recuento) y apunta la diferencia como movimiento. */
    void fijarCantidad(Long id, BigDecimal cantidad, OrigenMovimiento origen);
}
