package com.molinero.bodega.codigobarras;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Registro único de códigos de barras de todas las entidades: un mismo código no puede estar en dos entidades,
 * aunque sean de tablas distintas, y el escaneo lo resuelve con una sola consulta.
 *
 * <p>Uso desde un servicio: {@link #reservar} antes de guardar la entidad (también para una nueva, con id nulo) y
 * {@link #registrar} después, ya con el id; {@link #liberar} al borrarla. Todo dentro de la transacción del servicio.
 */
public interface CodigoBarrasService {

    /** Prefijo de los códigos que se generan para las botellas; no se admite en un código escrito a mano. */
    String PREFIJO_BOTELLA = TipoCodigo.BOTELLA.prefijo();

    /** Código que genera la aplicación para una entidad: prefijo del tipo e id ({@code COR-000012}). */
    static String codigoGenerado(TipoCodigo tipo, Long id) {
        return tipo.prefijo() + "%06d".formatted(id);
    }

    /** Código que recibe una botella sin código propio. Depende del id, así que se asigna tras guardarla. */
    static String codigoBotella(Long id) {
        return codigoGenerado(TipoCodigo.BOTELLA, id);
    }

    /**
     * Normaliza el código (sin espacios a los lados; vacío pasa a nulo) y comprueba que no lo use otra entidad.
     *
     * @param id id de la entidad, o nulo si aún no se ha guardado
     * @return el código normalizado, que es el que hay que guardar en la entidad
     * @throws IllegalStateException (409) si el código ya pertenece a otra entidad, o si empieza por
     *                               {@link #PREFIJO_BOTELLA} y no es el generado para esta botella
     */
    String reservar(TipoCodigo tipo, Long id, String codigo);

    /** Apunta el código a la entidad, sustituyendo el que tuviera; con código nulo, la entidad se queda sin él. */
    void registrar(TipoCodigo tipo, Long id, String codigo);

    void liberar(TipoCodigo tipo, Long id);

    /**
     * Para una entidad sin código: genera uno libre ({@link #codigoGenerado}, con sufijo {@code -2}, {@code -3}… si
     * alguien ya lo escribió a mano en otra ficha), se lo pasa a {@code guardar} para que lo ponga en la entidad y lo
     * registra. Si la entidad ya tiene código, lo devuelve sin tocar nada.
     *
     * @param codigoActual el código que tiene ahora la entidad, o nulo
     * @param guardar      pone el código en la entidad y la guarda, en la transacción de quien llama
     * @return el código de la entidad
     */
    String asegurar(TipoCodigo tipo, Long id, String codigoActual, Consumer<String> guardar);

    /**
     * Asigna {@code codigo} a una entidad que no tiene ninguno. Nunca sustituye el que ya tenga: cambiarlo es editar la
     * ficha.
     *
     * @param guardar pone el código en la entidad y la guarda, en la transacción de quien llama
     * @throws IllegalStateException (409) si la entidad ya tiene código o el nuevo pertenece a otra
     */
    void asociar(TipoCodigo tipo, Long id, String codigoActual, String codigo, Consumer<String> guardar);

    Optional<CodigoAsignado> buscar(String codigo);
}
