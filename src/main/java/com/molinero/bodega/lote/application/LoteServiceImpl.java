package com.molinero.bodega.lote.application;

import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.lote.*;
import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsosService;
import com.molinero.bodega.lote.domain.Lote;
import com.molinero.bodega.lote.infrastructure.persistence.LoteRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class LoteServiceImpl implements LoteService {
    private final LoteRepository loteRepository;
    private final CodigoBarrasService codigos;
    private final UsosService usos;

    @Override public Page<LoteResponse> findAll(Pageable p) { return loteRepository.findAll(p).map(LoteResponse::from); }
    @Override public LoteResponse findById(Long id) { return LoteResponse.from(entity(id)); }
    @Override public LoteResponse findByCodigo(String codigo) {
        return LoteResponse.from(loteRepository.findByCodigo(codigo).orElseThrow(() -> new EntityNotFoundException("Lote no encontrado: " + codigo)));
    }
    @Override public LoteResponse findByCodigoBarras(String cb) {
        return LoteResponse.from(loteRepository.findByCodigoBarras(cb).orElseThrow(() -> new EntityNotFoundException("Lote no encontrado con código de barras: " + cb)));
    }
    @Override @Transactional public LoteResponse create(LoteRequest r) {
        if (loteRepository.existsByCodigo(r.codigo())) throw new IllegalStateException("Ya existe un lote con código: " + r.codigo());
        var l = new Lote(); map(l, r); return LoteResponse.from(registrar(loteRepository.save(l)));
    }
    @Override @Transactional public LoteResponse update(Long id, LoteRequest r) {
        var l = entity(id);
        var existente = loteRepository.findByCodigo(r.codigo());
        if (existente.isPresent() && !existente.get().getId().equals(id)) throw new IllegalStateException("Ya existe un lote con código: " + r.codigo());
        map(l, r); return LoteResponse.from(registrar(loteRepository.save(l)));
    }
    @Override @Transactional public void delete(Long id) {
        var lote = entity(id);
        usos.comprobarSinUsos(Referenciable.LOTE, id, lote.getCodigo());  // vinos
        loteRepository.delete(lote); codigos.liberar(TipoCodigo.LOTE, id);
    }
    private Lote entity(Long id) { return loteRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Lote no encontrado: " + id)); }
    private void map(Lote l, LoteRequest r) { l.setCodigo(r.codigo()); l.setAnoCosecha(r.anoCosecha()); l.setVinedo(r.vinedo()); l.setVariedad(r.variedad()); l.setObservaciones(r.observaciones()); l.setCodigoBarras(codigos.reservar(TipoCodigo.LOTE, l.getId(), r.codigoBarras())); }

    /** Apunta el código de barras de la entidad ya guardada (y con id) en el registro común. */
    private Lote registrar(Lote entidad) {
        codigos.registrar(TipoCodigo.LOTE, entidad.getId(), entidad.getCodigoBarras());
        return entidad;
    }
}
