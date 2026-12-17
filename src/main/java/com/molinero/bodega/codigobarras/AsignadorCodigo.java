package com.molinero.bodega.codigobarras;

/**
 * Lo implementa cada módulo con código de barras (un componente interno de su {@code application/}) para que se
 * puedan generar códigos a las fichas que no tienen sin que quien los pide dependa de esos módulos. Mismo patrón
 * que {@code GestorStock} y {@code UsoEntidad}.
 */
public interface AsignadorCodigo {

    TipoCodigo tipo();

    /**
     * Código de la entidad; si no tiene, le asigna uno generado con {@link CodigoBarrasService#asegurar}.
     *
     * @throws jakarta.persistence.EntityNotFoundException (404) si la entidad no existe
     */
    String asegurarCodigo(Long id);
}
