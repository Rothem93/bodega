package com.molinero.bodega.barrica.infrastructure.persistence;

import com.molinero.bodega.barrica.TipoRecipiente;
import com.molinero.bodega.barrica.domain.Barrica;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface BarricaRepository extends JpaRepository<Barrica, Long> {

    @Query("SELECT b FROM Barrica b WHERE b.umbralWarning IS NOT NULL AND b.cantidad <= b.umbralWarning")
    List<Barrica> findBajoUmbral();

    Page<Barrica> findByTipoRecipiente(TipoRecipiente tipoRecipiente, Pageable pageable);

    Optional<Barrica> findByCodigoBarras(String codigoBarras);

    List<Barrica> findByVinoIdOrderByNombre(Long vinoId);

    long countByTipoBarricaId(Long tipoId);

    long countByVinoId(Long vinoId);
}
