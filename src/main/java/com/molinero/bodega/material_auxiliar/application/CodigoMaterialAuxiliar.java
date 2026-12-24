package com.molinero.bodega.material_auxiliar.application;

import com.molinero.bodega.codigobarras.AsignadorCodigo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.material_auxiliar.infrastructure.persistence.MaterialAuxiliarRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Código generado para las fichas de este módulo que no tienen (impresión de etiquetas) y código del paquete al recibirlo. */
@Component
@RequiredArgsConstructor
class CodigoMaterialAuxiliar implements AsignadorCodigo {

    private final MaterialAuxiliarRepository repository;
    private final CodigoBarrasService codigos;

    @Override public TipoCodigo tipo() { return TipoCodigo.MATERIAL_AUXILIAR; }

    @Override
    @Transactional
    public String asegurarCodigo(Long id) {
        var entidad = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Material auxiliar no encontrado: " + id));
        return codigos.asegurar(TipoCodigo.MATERIAL_AUXILIAR, id, entidad.getCodigoBarras(), codigo -> {
            entidad.setCodigoBarras(codigo);
            repository.saveAndFlush(entidad);
        });
    }

    @Override
    @Transactional
    public void asociarCodigo(Long id, String codigo) {
        var entidad = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Material auxiliar no encontrado: " + id));
        codigos.asociar(TipoCodigo.MATERIAL_AUXILIAR, id, entidad.getCodigoBarras(), codigo, nuevo -> {
            entidad.setCodigoBarras(nuevo);
            repository.saveAndFlush(entidad);
        });
    }
}
