package com.molinero.bodega.catalogo.infrastructure.persistence;

import com.molinero.bodega.catalogo.domain.TipoBarrica;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoBarricaRepository extends JpaRepository<TipoBarrica, Long> {
}
