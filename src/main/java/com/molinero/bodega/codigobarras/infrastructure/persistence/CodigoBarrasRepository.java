package com.molinero.bodega.codigobarras.infrastructure.persistence;

import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.codigobarras.domain.CodigoBarras;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CodigoBarrasRepository extends JpaRepository<CodigoBarras, Long> {

    Optional<CodigoBarras> findByCodigo(String codigo);

    Optional<CodigoBarras> findByTipoAndEntidadId(TipoCodigo tipo, Long entidadId);
}
