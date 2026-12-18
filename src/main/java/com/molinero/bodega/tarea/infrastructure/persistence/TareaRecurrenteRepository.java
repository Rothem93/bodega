package com.molinero.bodega.tarea.infrastructure.persistence;

import com.molinero.bodega.tarea.domain.TareaRecurrente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TareaRecurrenteRepository extends JpaRepository<TareaRecurrente, Long> {

    @Query("SELECT r.id FROM TareaRecurrente r WHERE r.activa = true")
    List<Long> findIdsActivas();

    long countByActivaTrueAndBarricaId(Long barricaId);

    long countByActivaTrueAndBarricaDestinoId(Long barricaId);
}
