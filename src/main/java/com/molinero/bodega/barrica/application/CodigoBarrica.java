package com.molinero.bodega.barrica.application;

import com.molinero.bodega.codigobarras.AsignadorCodigo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.barrica.infrastructure.persistence.BarricaRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Código generado para las fichas de este módulo que no tienen (impresión de etiquetas). */
@Component
@RequiredArgsConstructor
class CodigoBarrica implements AsignadorCodigo {

    private final BarricaRepository repository;
    private final CodigoBarrasService codigos;

    @Override public TipoCodigo tipo() { return TipoCodigo.BARRICA; }

    @Override
    @Transactional
    public String asegurarCodigo(Long id) {
        var entidad = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Barrica no encontrada: " + id));
        return codigos.asegurar(TipoCodigo.BARRICA, id, entidad.getCodigoBarras(), codigo -> {
            entidad.setCodigoBarras(codigo);
            repository.saveAndFlush(entidad);
        });
    }
}
