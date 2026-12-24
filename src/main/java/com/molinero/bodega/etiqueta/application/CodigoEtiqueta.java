package com.molinero.bodega.etiqueta.application;

import com.molinero.bodega.codigobarras.AsignadorCodigo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.etiqueta.infrastructure.persistence.EtiquetaRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Código generado para las fichas de este módulo que no tienen (impresión de etiquetas) y código del paquete al recibirlo. */
@Component
@RequiredArgsConstructor
class CodigoEtiqueta implements AsignadorCodigo {

    private final EtiquetaRepository repository;
    private final CodigoBarrasService codigos;

    @Override public TipoCodigo tipo() { return TipoCodigo.ETIQUETA; }

    @Override
    @Transactional
    public String asegurarCodigo(Long id) {
        var entidad = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Etiqueta no encontrada: " + id));
        return codigos.asegurar(TipoCodigo.ETIQUETA, id, entidad.getCodigoBarras(), codigo -> {
            entidad.setCodigoBarras(codigo);
            repository.saveAndFlush(entidad);
        });
    }

    @Override
    @Transactional
    public void asociarCodigo(Long id, String codigo) {
        var entidad = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Etiqueta no encontrada: " + id));
        codigos.asociar(TipoCodigo.ETIQUETA, id, entidad.getCodigoBarras(), codigo, nuevo -> {
            entidad.setCodigoBarras(nuevo);
            repository.saveAndFlush(entidad);
        });
    }
}
