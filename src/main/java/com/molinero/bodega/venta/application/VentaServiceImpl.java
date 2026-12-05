package com.molinero.bodega.venta.application;

import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.venta.*;
import com.molinero.bodega.venta.domain.Venta;
import com.molinero.bodega.venta.infrastructure.persistence.VentaRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class VentaServiceImpl implements VentaService {

    private final VentaRepository ventaRepository;
    private final BotellaService botellaService;

    @Override
    public Page<VentaResponse> findAll(Pageable pageable) {
        return ventaRepository.findAll(pageable).map(VentaResponse::from);
    }

    @Override
    public VentaResponse findById(Long id) {
        return VentaResponse.from(entity(id));
    }

    @Override
    @Transactional
    public VentaResponse create(VentaRequest request) {
        botellaService.decrementarCantidad(request.botellaId(), request.cantidad());

        var venta = new Venta();
        venta.setFecha(LocalDateTime.now());
        venta.setBotellaId(request.botellaId());
        venta.setCantidad(request.cantidad());
        venta.setPrecioUnitario(request.precioUnitario());
        venta.setObservaciones(request.observaciones());
        return VentaResponse.from(ventaRepository.save(venta));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        var venta = entity(id);
        botellaService.incrementarCantidad(venta.getBotellaId(), venta.getCantidad());
        ventaRepository.delete(venta);
    }

    private Venta entity(Long id) {
        return ventaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Venta no encontrada: " + id));
    }
}
