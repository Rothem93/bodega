package com.molinero.bodega.botella.application;

import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.botella.BotellaRequest;
import com.molinero.bodega.botella.BotellaResponse;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.botella.domain.Botella;
import com.molinero.bodega.botella.infrastructure.persistence.BotellaRepository;
import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsosService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BotellaServiceImpl implements BotellaService {

    private final BotellaRepository botellaRepository;
    private final CodigoBarrasService codigos;
    private final UsosService usos;

    @Override
    public Page<BotellaResponse> findAll(Pageable pageable) {
        return botellaRepository.findAll(pageable).map(BotellaResponse::from);
    }

    @Override
    public BotellaResponse findById(Long id) {
        return BotellaResponse.from(findEntityById(id));
    }

    @Override
    public List<BotellaResponse> findAllById(Collection<Long> ids) {
        return botellaRepository.findAllById(ids).stream().map(BotellaResponse::from).toList();
    }

    @Override
    public BotellaResponse findByCodigoBarras(String codigoBarras) {
        return BotellaResponse.from(botellaRepository.findByCodigoBarras(codigoBarras)
                .orElseThrow(() -> new EntityNotFoundException("Botella no encontrada con código de barras: " + codigoBarras)));
    }

    @Override
    @Transactional
    public BotellaResponse create(BotellaRequest request) {
        var botella = new Botella();
        mapFromRequest(botella, request);
        botella = botellaRepository.save(botella);
        if (botella.getCodigoBarras() == null) {
            // Sin código no se podría escanear. Depende del id, así que se asigna tras guardar; se persiste al
            // confirmar la transacción. Si alguien lo hubiera puesto a mano en otra entidad, registrar da 409.
            botella.setCodigoBarras(CodigoBarrasService.codigoBotella(botella.getId()));
        }
        codigos.registrar(TipoCodigo.BOTELLA, botella.getId(), botella.getCodigoBarras());
        return BotellaResponse.from(botella);
    }

    @Override
    @Transactional
    public BotellaResponse update(Long id, BotellaRequest request) {
        var botella = findEntityById(id);
        var codigoActual = botella.getCodigoBarras();
        mapFromRequest(botella, request);
        if (botella.getCodigoBarras() == null) {
            botella.setCodigoBarras(codigoActual); // editar sin código no borra el que ya tenía
        }
        botella = botellaRepository.save(botella);
        codigos.registrar(TipoCodigo.BOTELLA, botella.getId(), botella.getCodigoBarras());
        return BotellaResponse.from(botella);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!botellaRepository.existsById(id))
            throw new EntityNotFoundException("Botella no encontrada: " + id);
        usos.comprobarSinUsos(Referenciable.BOTELLA, id, "#" + id);  // ventas
        botellaRepository.deleteById(id);
        codigos.liberar(TipoCodigo.BOTELLA, id);
    }

    @Override
    @Transactional
    public void decrementarCantidad(Long id, int cantidad) {
        // Un valor negativo sumaría stock en vez de restarlo; las peticiones ya lo validan, esto protege las llamadas internas.
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + cantidad);
        var botella = findEntityById(id);
        int nuevaCantidad = botella.getCantidad() - cantidad;
        if (nuevaCantidad < 0) {
            throw new IllegalStateException(
                    "Stock insuficiente de botellas (disponible: %d, solicitado: %d)"
                            .formatted(botella.getCantidad(), cantidad));
        }
        botella.setCantidad(nuevaCantidad);
        botellaRepository.save(botella);
    }

    @Override
    @Transactional
    public void incrementarCantidad(Long id, int cantidad) {
        // Un valor negativo sumaría stock en vez de restarlo; las peticiones ya lo validan, esto protege las llamadas internas.
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + cantidad);
        var botella = findEntityById(id);
        botella.setCantidad(botella.getCantidad() + cantidad);
        botellaRepository.save(botella);
    }

    private Botella findEntityById(Long id) {
        return botellaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Botella no encontrada: " + id));
    }

    private void mapFromRequest(Botella botella, BotellaRequest request) {
        botella.setFechaEmbotellado(request.fechaEmbotellado());
        botella.setFechaParaVenta(request.fechaParaVenta());
        botella.setCantidad(request.cantidad());
        botella.setVinoId(request.vinoId());
        botella.setTipoUvaId(request.tipoUvaId());
        botella.setTipoBarricaId(request.tipoBarricaId());
        botella.setTipoCorchoId(request.tipoCorchoId());
        botella.setTipoVinoId(request.tipoVinoId());
        botella.setTipoCanulaId(request.tipoCanulaId());
        botella.setEtiquetaDelanteraId(request.etiquetaDelanteraId());
        botella.setEtiquetaTraseraId(request.etiquetaTraseraId());
        botella.setCodigoBarras(codigos.reservar(TipoCodigo.BOTELLA, botella.getId(), request.codigoBarras()));
    }
}
