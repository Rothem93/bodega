package com.molinero.bodega.operacion;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/** Operaciones de bodega (trasiego…): cambian el vino de varios recipientes a la vez y quedan en el historial. */
public interface OperacionService {

    /**
     * Trasiega en una transacción: descuenta del origen los litros y la merma, mete los litros en cada destino (vacío
     * o con el mismo vino) y, si el origen se queda sin vino, lo vacía. Los movimientos llevan la referencia
     * "Operación #id". 409 si falta vino o espacio, o un destino tiene otro vino; nada cambia entonces.
     *
     * @param tareaId tarea que lo ejecuta, o nulo
     */
    OperacionResponse trasegar(TrasiegoRequest request, Long tareaId);

    /**
     * Como el trasiego, pero cada destino debe tener ya el mismo vino que el origen (409 si está vacío o tiene otro).
     * Movimientos con motivo RELLENO.
     */
    OperacionResponse rellenar(RellenoRequest request);

    /** Descuenta los litros perdidos (motivo MERMA); si el recipiente se queda a 0, pierde el vino. 409 si no hay tanto. */
    OperacionResponse registrarMerma(MermaRequest request);

    /**
     * Mezcla el vino de los orígenes (al menos dos vinos distintos) en los destinos, vacíos o con el vino resultante.
     * Crea el vino si es nuevo (coste: media ponderada de los de origen) y le suma la composición. Movimientos con
     * motivo COUPAGE. 409 si las sumas no cuadran, falta vino o un destino tiene otro vino.
     */
    OperacionResponse coupage(CoupageRequest request);

    /**
     * Trata cada recipiente con {@code litros / 100 × dosis} del producto (pasado a su unidad) y apunta una operación
     * por recipiente; descuenta el producto con motivo TRATAMIENTO. 409 si el producto está caducado, no hay bastante
     * o un recipiente no tiene vino.
     */
    List<OperacionResponse> tratar(TratamientoRequest request);

    /** Historial, lo más reciente primero; con {@code barricaId}, las operaciones en que el recipiente es origen o destino. */
    Page<OperacionResponse> buscar(Long barricaId, Pageable pageable);

    /** Operaciones hechas sobre un vino (en coupage, las que lo produjeron), las últimas primero. */
    List<OperacionResponse> buscarPorVino(Long vinoId);
}
