package com.molinero.bodega.producto_enologico.infrastructure.persistence;

import com.molinero.bodega.producto_enologico.domain.ProductoEnologico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ProductoEnologicoRepository extends JpaRepository<ProductoEnologico, Long> {

    @Query("SELECT p FROM ProductoEnologico p WHERE p.umbralWarning IS NOT NULL AND p.cantidad <= p.umbralWarning")
    List<ProductoEnologico> findBajoUmbral();

    Optional<ProductoEnologico> findByCodigoBarras(String codigoBarras);

    @Query("SELECT p FROM ProductoEnologico p WHERE p.fechaCaducidad IS NOT NULL AND p.fechaCaducidad < :hoy")
    List<ProductoEnologico> findCaducados(@Param("hoy") LocalDate hoy);

    @Query("SELECT p FROM ProductoEnologico p WHERE p.fechaCaducidad IS NOT NULL AND p.fechaCaducidad BETWEEN :hoy AND :limite")
    List<ProductoEnologico> findProximosACaducar(@Param("hoy") LocalDate hoy, @Param("limite") LocalDate limite);

    long countByTipoProductoEnologicoId(Long tipoId);
}
