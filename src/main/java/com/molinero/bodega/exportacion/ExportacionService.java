package com.molinero.bodega.exportacion;

import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.TipoStock;

import java.time.LocalDate;

/**
 * Exportación a CSV para Excel en español: separador {@code ;}, coma decimal, UTF-8 con BOM.
 * Los textos que empiezan por {@code = + - @} van precedidos de un apóstrofo para que Excel no los
 * tome como fórmulas.
 */
public interface ExportacionService {

    /** Existencias actuales de todo lo que tiene stock: recipientes, botellas y materiales. */
    byte[] existencias();

    /** Historial de movimientos de stock, con filtros opcionales (fechas incluidas). */
    byte[] movimientos(TipoStock tipo, Long entidadId, MotivoMovimiento motivo, LocalDate desde, LocalDate hasta);

    /** Ventas, con fechas opcionales (incluidas). */
    byte[] ventas(LocalDate desde, LocalDate hasta);
}
