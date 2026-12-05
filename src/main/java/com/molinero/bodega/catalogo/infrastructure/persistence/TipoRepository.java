package com.molinero.bodega.catalogo.infrastructure.persistence;

import com.molinero.bodega.catalogo.domain.TipoBase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

/** Consultas comunes a todos los catálogos de tipos. */
@NoRepositoryBean
public interface TipoRepository<T extends TipoBase> extends JpaRepository<T, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
