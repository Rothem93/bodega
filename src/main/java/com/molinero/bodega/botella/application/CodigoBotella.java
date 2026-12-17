package com.molinero.bodega.botella.application;

import com.molinero.bodega.codigobarras.AsignadorCodigo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.botella.infrastructure.persistence.BotellaRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Código generado para las fichas de este módulo que no tienen (impresión de etiquetas). */
@Component
@RequiredArgsConstructor
class CodigoBotella implements AsignadorCodigo {

    private final BotellaRepository repository;
    private final CodigoBarrasService codigos;

    @Override public TipoCodigo tipo() { return TipoCodigo.BOTELLA; }

    @Override
    @Transactional
    public String asegurarCodigo(Long id) {
        var entidad = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Botella no encontrada: " + id));
        return codigos.asegurar(TipoCodigo.BOTELLA, id, entidad.getCodigoBarras(), codigo -> {
            entidad.setCodigoBarras(codigo);
            repository.saveAndFlush(entidad);
        });
    }
}
