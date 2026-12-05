package com.molinero.bodega.venta;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface VentaService {
    Page<VentaResponse> findAll(Pageable pageable);

    /** Ventas filtradas; cada filtro nulo no restringe. {@code desde} y {@code hasta} son días, los dos incluidos. */
    Page<VentaResponse> buscar(LocalDate desde, LocalDate hasta, Long botellaId, Pageable pageable);

    VentaResumenResponse resumen(LocalDate desde, LocalDate hasta);
    VentaResponse findById(Long id);
    VentaResponse create(VentaRequest request);
    void delete(Long id);
}
