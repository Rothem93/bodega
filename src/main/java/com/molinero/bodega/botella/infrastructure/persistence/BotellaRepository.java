package com.molinero.bodega.botella.infrastructure.persistence;

import com.molinero.bodega.botella.domain.Botella;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BotellaRepository extends JpaRepository<Botella, Long> {

    Optional<Botella> findByCodigoBarras(String codigoBarras);

    long countByTipoUvaId(Long tipoId);

    long countByVinoId(Long vinoId);

    List<Botella> findByVinoIdOrderByFechaEmbotelladoDesc(Long vinoId);

    long countByEtiquetaDelanteraIdOrEtiquetaTraseraId(Long delanteraId, Long traseraId);

    long countByTipoBarricaId(Long tipoId);

    long countByTipoCorchoId(Long tipoId);

    long countByTipoVinoId(Long tipoId);

    long countByTipoCanulaId(Long tipoId);
}
