package com.molinero.bodega.movimiento;

import com.molinero.bodega.movimiento.domain.MovimientoStock;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** {@code cantidad} es el cambio con signo (negativo si salió stock); {@code cantidadResultante}, lo que quedó. */
public record MovimientoResponse(Long id, TipoStock tipo, Long entidadId, String nombreEntidad, MotivoMovimiento motivo,
                                 BigDecimal cantidad, BigDecimal cantidadResultante, LocalDateTime fecha,
                                 String usuario, String referencia, String observaciones) {

    public static MovimientoResponse from(MovimientoStock m, String nombreEntidad) {
        return new MovimientoResponse(m.getId(), m.getTipo(), m.getEntidadId(), nombreEntidad, m.getMotivo(),
                m.getCantidad(), m.getCantidadResultante(), m.getFecha(), m.getUsuario(), m.getReferencia(),
                m.getObservaciones());
    }
}
