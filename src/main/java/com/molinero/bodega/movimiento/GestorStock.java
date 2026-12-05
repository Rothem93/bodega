package com.molinero.bodega.movimiento;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Lo implementa cada módulo con stock (un componente interno de su {@code application/}) para que las entradas y los
 * ajustes genéricos de {@code /api/movimientos} lleguen a su servicio sin que este módulo dependa de ellos, lo que
 * crearía ciclos. Mismo patrón que {@code UsoEntidad}. El servicio del módulo registra el movimiento al cambiar el stock.
 */
public interface GestorStock {

    TipoStock tipo();

    /** Nombre para mostrar en el historial; vacío si la entidad ya no existe. */
    Optional<String> nombre(Long id);

    /** Suma {@code cantidad} (positiva) al stock. */
    void entrada(Long id, BigDecimal cantidad, OrigenMovimiento origen);

    /** Fija el stock a {@code cantidad}. */
    void fijar(Long id, BigDecimal cantidad, OrigenMovimiento origen);
}
