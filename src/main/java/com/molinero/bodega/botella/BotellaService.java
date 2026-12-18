package com.molinero.bodega.botella;

import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.OrigenMovimiento;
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

    /** Botellas de un vino, las últimas embotelladas primero. */
    List<BotellaResponse> findByVinoId(Long vinoId);

    /** Alta a mano: la cantidad inicial se apunta como movimiento ALTA. */
    default BotellaResponse create(BotellaRequest request) {
        return create(request, OrigenMovimiento.de(MotivoMovimiento.ALTA));
    }

    /** Alta con el motivo de quien la crea (EMBOTELLADO desde el embotellado). */
    BotellaResponse create(BotellaRequest request, OrigenMovimiento origen);

    /** {@code version}: la que tenía la ficha al abrir el formulario (cabecera If-Match); 409 si ya no es la actual. */
    BotellaResponse update(Long id, BotellaRequest request, Long version);

    default BotellaResponse update(Long id, BotellaRequest request) {
        return update(id, request, null);
    }

    void delete(Long id);

    /** Resta stock y apunta el movimiento; 409 si no hay bastante. */
    void decrementarCantidad(Long id, int cantidad, OrigenMovimiento origen);

    /** Suma stock y apunta el movimiento. */
    void incrementarCantidad(Long id, int cantidad, OrigenMovimiento origen);

    /** Fija el stock (recuento) y apunta la diferencia como movimiento. */
    void fijarCantidad(Long id, int cantidad, OrigenMovimiento origen);
}
