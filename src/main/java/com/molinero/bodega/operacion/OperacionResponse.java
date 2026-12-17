package com.molinero.bodega.operacion;

import com.molinero.bodega.operacion.domain.OperacionBodega;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Una operación del historial.
 *
 * @param litros  litros que llegaron a los destinos (sin la merma); 0 en una MERMA
 * @param origenes recipientes de los que salió el vino en un COUPAGE (en las demás, {@code barricaOrigenId})
 * @param productoEnologicoId en un TRATAMIENTO, el producto añadido; {@code cantidadProducto} en su unidad y
 *                            {@code dosis} por hL en su unidad base
 * @param tareaId tarea que la ejecutó, o nulo si se hizo a mano
 */
public record OperacionResponse(
        Long id,
        TipoOperacion tipo,
        LocalDateTime fecha,
        String usuario,
        Long barricaOrigenId,
        Long vinoId,
        BigDecimal litros,
        BigDecimal mermaLitros,
        List<DestinoTrasiego> destinos,
        List<DestinoTrasiego> origenes,
        String observaciones,
        Long tareaId,
        Long productoEnologicoId,
        BigDecimal cantidadProducto,
        BigDecimal dosis
) {

    public static OperacionResponse from(OperacionBodega o) {
        var destinos = o.getDestinos().stream().map(d -> new DestinoTrasiego(d.getBarricaId(), d.getLitros())).toList();
        var origenes = o.getOrigenes().stream().map(d -> new DestinoTrasiego(d.getBarricaId(), d.getLitros())).toList();
        return new OperacionResponse(o.getId(), o.getTipo(), o.getFecha(), o.getUsuario(), o.getBarricaOrigenId(),
                o.getVinoId(), o.getLitros(), o.getMermaLitros(), destinos, origenes, o.getObservaciones(), o.getTareaId(),
                o.getProductoEnologicoId(), o.getCantidadProducto(), o.getDosis());
    }
}
