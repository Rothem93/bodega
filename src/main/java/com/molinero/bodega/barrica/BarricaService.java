package com.molinero.bodega.barrica;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

public interface BarricaService {

    Page<BarricaResponse> findAll(Pageable pageable);

    BarricaResponse findById(Long id);

    BarricaResponse findByCodigoBarras(String codigoBarras);

    BarricaResponse create(BarricaRequest request);

    BarricaResponse update(Long id, BarricaRequest request);

    void delete(Long id);

    List<BarricaResponse> findBajoUmbral();

    /** Barricas que contienen ahora el vino. */
    List<BarricaResponse> findByVinoId(Long vinoId);

    void decrementarCantidad(Long id, BigDecimal litros);

    void vaciar(Long id);

    /** Llena la barrica con {@code cantidad} litros del vino indicado; si contiene otro vino, hay que vaciarla antes. */
    void llenar(Long id, BigDecimal cantidad, Long vinoId);

    void limpiar(Long id);
}
