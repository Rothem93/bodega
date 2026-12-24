package com.molinero.bodega.canula.application;

import com.molinero.bodega.codigobarras.AsignadorCodigo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.canula.infrastructure.persistence.CanulaRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Código generado para las fichas de este módulo que no tienen (impresión de etiquetas) y código del paquete al recibirlo. */
@Component
@RequiredArgsConstructor
class CodigoCanula implements AsignadorCodigo {

    private final CanulaRepository repository;
    private final CodigoBarrasService codigos;

    @Override public TipoCodigo tipo() { return TipoCodigo.CANULA; }

    @Override
    @Transactional
    public String asegurarCodigo(Long id) {
        var entidad = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cánula no encontrada: " + id));
        return codigos.asegurar(TipoCodigo.CANULA, id, entidad.getCodigoBarras(), codigo -> {
            entidad.setCodigoBarras(codigo);
            repository.saveAndFlush(entidad);
        });
    }

    @Override
    @Transactional
    public void asociarCodigo(Long id, String codigo) {
        var entidad = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Cánula no encontrada: " + id));
        codigos.asociar(TipoCodigo.CANULA, id, entidad.getCodigoBarras(), codigo, nuevo -> {
            entidad.setCodigoBarras(nuevo);
            repository.saveAndFlush(entidad);
        });
    }
}
