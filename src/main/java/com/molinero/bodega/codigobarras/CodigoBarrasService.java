package com.molinero.bodega.codigobarras;

import java.util.Optional;

/**
 * Registro único de códigos de barras de todas las entidades: un mismo código no puede estar en dos entidades,
 * aunque sean de tablas distintas, y el escaneo lo resuelve con una sola consulta.
 *
 * <p>Uso desde un servicio: {@link #reservar} antes de guardar la entidad (también para una nueva, con id nulo) y
 * {@link #registrar} después, ya con el id; {@link #liberar} al borrarla. Todo dentro de la transacción del servicio.
 */
public interface CodigoBarrasService {

    /**
     * Normaliza el código (sin espacios a los lados; vacío pasa a nulo) y comprueba que no lo use otra entidad.
     *
     * @param id id de la entidad, o nulo si aún no se ha guardado
     * @return el código normalizado, que es el que hay que guardar en la entidad
     * @throws IllegalStateException (409) si el código ya pertenece a otra entidad
     */
    String reservar(TipoCodigo tipo, Long id, String codigo);

    /** Apunta el código a la entidad, sustituyendo el que tuviera; con código nulo, la entidad se queda sin él. */
    void registrar(TipoCodigo tipo, Long id, String codigo);

    void liberar(TipoCodigo tipo, Long id);

    Optional<CodigoAsignado> buscar(String codigo);
}
