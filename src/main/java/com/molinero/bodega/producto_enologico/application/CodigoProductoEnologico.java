package com.molinero.bodega.producto_enologico.application;

import com.molinero.bodega.codigobarras.AsignadorCodigo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.producto_enologico.infrastructure.persistence.ProductoEnologicoRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Código generado para las fichas de este módulo que no tienen (impresión de etiquetas) y código del paquete al recibirlo. */
@Component
@RequiredArgsConstructor
class CodigoProductoEnologico implements AsignadorCodigo {

    private final ProductoEnologicoRepository repository;
    private final CodigoBarrasService codigos;

    @Override public TipoCodigo tipo() { return TipoCodigo.PRODUCTO_ENOLOGICO; }

    @Override
    @Transactional
    public String asegurarCodigo(Long id) {
        var entidad = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Producto enológico no encontrado: " + id));
        return codigos.asegurar(TipoCodigo.PRODUCTO_ENOLOGICO, id, entidad.getCodigoBarras(), codigo -> {
            entidad.setCodigoBarras(codigo);
            repository.saveAndFlush(entidad);
        });
    }

    @Override
    @Transactional
    public void asociarCodigo(Long id, String codigo) {
        var entidad = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Producto enológico no encontrado: " + id));
        codigos.asociar(TipoCodigo.PRODUCTO_ENOLOGICO, id, entidad.getCodigoBarras(), codigo, nuevo -> {
            entidad.setCodigoBarras(nuevo);
            repository.saveAndFlush(entidad);
        });
    }
}
