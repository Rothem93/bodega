package com.molinero.bodega.barrica;

import com.molinero.bodega.barrica.domain.Barrica;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BarricaResponse(
        Long id,
        String nombre,
        BigDecimal capacidad,
        BigDecimal cantidad,
        LocalDateTime fechaLlenado,
        LocalDateTime fechaVaciado,
        BigDecimal graduacion,
        BigDecimal umbralWarning,
        Long tipoBarricaId,
        Long vinoId,
        String codigoBarras,
        Long version,
        TipoRecipiente tipoRecipiente,
        Tostado tostado,
        Integer anioBarrica,
        Integer usos,
        String zona,
        String fila,
        String altura
) {

    /** Sin datos de crianza ni ubicación. */
    public BarricaResponse(Long id, String nombre, BigDecimal capacidad, BigDecimal cantidad, LocalDateTime fechaLlenado,
                           LocalDateTime fechaVaciado, BigDecimal graduacion, BigDecimal umbralWarning,
                           Long tipoBarricaId, Long vinoId, String codigoBarras, Long version,
                           TipoRecipiente tipoRecipiente) {
        this(id, nombre, capacidad, cantidad, fechaLlenado, fechaVaciado, graduacion, umbralWarning, tipoBarricaId,
                vinoId, codigoBarras, version, tipoRecipiente, null, null, 0, null, null, null);
    }

    public static BarricaResponse from(Barrica b) {
        return new BarricaResponse(
                b.getId(), b.getNombre(), b.getCapacidad(), b.getCantidad(),
                b.getFechaLlenado(), b.getFechaVaciado(), b.getGraduacion(),
                b.getUmbralWarning(), b.getTipoBarricaId(), b.getVinoId(), b.getCodigoBarras(),
                b.getVersion(), b.getTipoRecipiente(), b.getTostado(), b.getAnioBarrica(), b.getUsos(),
                b.getZona(), b.getFila(), b.getAltura()
        );
    }
}
