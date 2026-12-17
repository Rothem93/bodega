package com.molinero.bodega.barrica;

import com.molinero.bodega.movimiento.OrigenMovimiento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

public interface BarricaService {

    Page<BarricaResponse> findAll(Pageable pageable);

    /** Solo los recipientes del tipo; con {@code tipo} nulo, todos. */
    Page<BarricaResponse> findAll(Pageable pageable, TipoRecipiente tipo);

    BarricaResponse findById(Long id);

    BarricaResponse findByCodigoBarras(String codigoBarras);

    BarricaResponse create(BarricaRequest request);

    /** {@code version}: la que tenía la ficha al abrir el formulario (cabecera If-Match); 409 si ya no es la actual. */
    BarricaResponse update(Long id, BarricaRequest request, Long version);

    default BarricaResponse update(Long id, BarricaRequest request) {
        return update(id, request, null);
    }

    void delete(Long id);

    List<BarricaResponse> findBajoUmbral();

    /** Barricas que contienen ahora el vino. */
    List<BarricaResponse> findByVinoId(Long vinoId);

    /** Resta litros y apunta el movimiento; 409 si no hay bastantes. */
    void decrementarCantidad(Long id, BigDecimal litros, OrigenMovimiento origen);

    /** Fija los litros (recuento, merma) y apunta la diferencia; 409 si supera la capacidad. */
    void fijarCantidad(Long id, BigDecimal litros, OrigenMovimiento origen);

    /** Deja la barrica sin vino; los litros que tuviera salen como movimiento VACIADO. */
    void vaciar(Long id, String referencia);

    /** Llena la barrica con {@code cantidad} litros del vino indicado; si contiene otro vino, hay que vaciarla antes. */
    void llenar(Long id, BigDecimal cantidad, Long vinoId, String referencia);

    /**
     * Añade {@code litros} del vino a la barrica (trasiego, relleno): debe estar vacía o contener ese mismo vino y no
     * pasar de su capacidad; 409 si no. Si estaba vacía, fija el vino y la fecha de llenado.
     */
    void recibir(Long id, BigDecimal litros, Long vinoId, OrigenMovimiento origen);

    /** Vacía y limpia la barrica; los litros que tuviera salen como movimiento LIMPIEZA. */
    void limpiar(Long id, String referencia);
}
