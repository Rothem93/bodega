package com.molinero.bodega.catalogo.application;

import com.molinero.bodega.catalogo.*;
import com.molinero.bodega.catalogo.domain.*;
import com.molinero.bodega.catalogo.infrastructure.persistence.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CatalogoServiceImpl implements CatalogoService {

    private final TipoUvaRepository tipoUvaRepository;
    private final TipoBarricaRepository tipoBarricaRepository;
    private final TipoCorchoRepository tipoCorchoRepository;
    private final TipoVinoRepository tipoVinoRepository;
    private final TipoCanulaRepository tipoCanulaRepository;
    private final TipoEtiquetaRepository tipoEtiquetaRepository;
    private final TipoProductoEnologicoRepository tipoProductoEnologicoRepository;
    private final TipoMaterialAuxiliarRepository tipoMaterialAuxiliarRepository;

    // --- TipoUva ---

    @Override public Page<CatalogoResponse> findAllTiposUva(Pageable pageable) {
        return tipoUvaRepository.findAll(pageable).map(CatalogoResponse::from);
    }
    @Override public CatalogoResponse findTipoUvaById(Long id) {
        return CatalogoResponse.from(tipoUvaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("TipoUva no encontrado: " + id)));
    }
    @Override @Transactional public CatalogoResponse createTipoUva(String nombre) {
        var tipo = new TipoUva(); tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoUvaRepository.save(tipo));
    }
    @Override @Transactional public CatalogoResponse updateTipoUva(Long id, String nombre) {
        var tipo = tipoUvaRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("TipoUva no encontrado: " + id));
        tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoUvaRepository.save(tipo));
    }
    @Override @Transactional public void deleteTipoUva(Long id) {
        if (!tipoUvaRepository.existsById(id)) throw new EntityNotFoundException("TipoUva no encontrado: " + id);
        tipoUvaRepository.deleteById(id);
    }

    // --- TipoBarrica ---

    @Override public Page<CatalogoResponse> findAllTiposBarrica(Pageable pageable) {
        return tipoBarricaRepository.findAll(pageable).map(CatalogoResponse::from);
    }
    @Override public CatalogoResponse findTipoBarricaById(Long id) {
        return CatalogoResponse.from(tipoBarricaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("TipoBarrica no encontrado: " + id)));
    }
    @Override @Transactional public CatalogoResponse createTipoBarrica(String nombre) {
        var tipo = new TipoBarrica(); tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoBarricaRepository.save(tipo));
    }
    @Override @Transactional public CatalogoResponse updateTipoBarrica(Long id, String nombre) {
        var tipo = tipoBarricaRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("TipoBarrica no encontrado: " + id));
        tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoBarricaRepository.save(tipo));
    }
    @Override @Transactional public void deleteTipoBarrica(Long id) {
        if (!tipoBarricaRepository.existsById(id)) throw new EntityNotFoundException("TipoBarrica no encontrado: " + id);
        tipoBarricaRepository.deleteById(id);
    }

    // --- TipoCorcho ---

    @Override public Page<CatalogoResponse> findAllTiposCorcho(Pageable pageable) {
        return tipoCorchoRepository.findAll(pageable).map(CatalogoResponse::from);
    }
    @Override public CatalogoResponse findTipoCorchoById(Long id) {
        return CatalogoResponse.from(tipoCorchoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("TipoCorcho no encontrado: " + id)));
    }
    @Override @Transactional public CatalogoResponse createTipoCorcho(String nombre) {
        var tipo = new TipoCorcho(); tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoCorchoRepository.save(tipo));
    }
    @Override @Transactional public CatalogoResponse updateTipoCorcho(Long id, String nombre) {
        var tipo = tipoCorchoRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("TipoCorcho no encontrado: " + id));
        tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoCorchoRepository.save(tipo));
    }
    @Override @Transactional public void deleteTipoCorcho(Long id) {
        if (!tipoCorchoRepository.existsById(id)) throw new EntityNotFoundException("TipoCorcho no encontrado: " + id);
        tipoCorchoRepository.deleteById(id);
    }

    // --- TipoVino ---

    @Override public Page<CatalogoResponse> findAllTiposVino(Pageable pageable) {
        return tipoVinoRepository.findAll(pageable).map(CatalogoResponse::from);
    }
    @Override public CatalogoResponse findTipoVinoById(Long id) {
        return CatalogoResponse.from(tipoVinoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("TipoVino no encontrado: " + id)));
    }
    @Override @Transactional public CatalogoResponse createTipoVino(String nombre) {
        var tipo = new TipoVino(); tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoVinoRepository.save(tipo));
    }
    @Override @Transactional public CatalogoResponse updateTipoVino(Long id, String nombre) {
        var tipo = tipoVinoRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("TipoVino no encontrado: " + id));
        tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoVinoRepository.save(tipo));
    }
    @Override @Transactional public void deleteTipoVino(Long id) {
        if (!tipoVinoRepository.existsById(id)) throw new EntityNotFoundException("TipoVino no encontrado: " + id);
        tipoVinoRepository.deleteById(id);
    }

    // --- TipoCanula ---

    @Override public Page<CatalogoResponse> findAllTiposCanula(Pageable pageable) {
        return tipoCanulaRepository.findAll(pageable).map(CatalogoResponse::from);
    }
    @Override public CatalogoResponse findTipoCanulaById(Long id) {
        return CatalogoResponse.from(tipoCanulaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("TipoCanula no encontrado: " + id)));
    }
    @Override @Transactional public CatalogoResponse createTipoCanula(String nombre) {
        var tipo = new TipoCanula(); tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoCanulaRepository.save(tipo));
    }
    @Override @Transactional public CatalogoResponse updateTipoCanula(Long id, String nombre) {
        var tipo = tipoCanulaRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("TipoCanula no encontrado: " + id));
        tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoCanulaRepository.save(tipo));
    }
    @Override @Transactional public void deleteTipoCanula(Long id) {
        if (!tipoCanulaRepository.existsById(id)) throw new EntityNotFoundException("TipoCanula no encontrado: " + id);
        tipoCanulaRepository.deleteById(id);
    }

    // --- TipoEtiqueta ---

    @Override public Page<CatalogoResponse> findAllTiposEtiqueta(Pageable pageable) {
        return tipoEtiquetaRepository.findAll(pageable).map(CatalogoResponse::from);
    }
    @Override public CatalogoResponse findTipoEtiquetaById(Long id) {
        return CatalogoResponse.from(tipoEtiquetaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("TipoEtiqueta no encontrado: " + id)));
    }
    @Override @Transactional public CatalogoResponse createTipoEtiqueta(String nombre) {
        var tipo = new TipoEtiqueta(); tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoEtiquetaRepository.save(tipo));
    }
    @Override @Transactional public CatalogoResponse updateTipoEtiqueta(Long id, String nombre) {
        var tipo = tipoEtiquetaRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("TipoEtiqueta no encontrado: " + id));
        tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoEtiquetaRepository.save(tipo));
    }
    @Override @Transactional public void deleteTipoEtiqueta(Long id) {
        if (!tipoEtiquetaRepository.existsById(id)) throw new EntityNotFoundException("TipoEtiqueta no encontrado: " + id);
        tipoEtiquetaRepository.deleteById(id);
    }

    // --- TipoProductoEnologico ---

    @Override public Page<CatalogoResponse> findAllTiposProductoEnologico(Pageable pageable) {
        return tipoProductoEnologicoRepository.findAll(pageable).map(CatalogoResponse::from);
    }
    @Override public CatalogoResponse findTipoProductoEnologicoById(Long id) {
        return CatalogoResponse.from(tipoProductoEnologicoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("TipoProductoEnologico no encontrado: " + id)));
    }
    @Override @Transactional public CatalogoResponse createTipoProductoEnologico(String nombre) {
        var tipo = new TipoProductoEnologico(); tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoProductoEnologicoRepository.save(tipo));
    }
    @Override @Transactional public CatalogoResponse updateTipoProductoEnologico(Long id, String nombre) {
        var tipo = tipoProductoEnologicoRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("TipoProductoEnologico no encontrado: " + id));
        tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoProductoEnologicoRepository.save(tipo));
    }
    @Override @Transactional public void deleteTipoProductoEnologico(Long id) {
        if (!tipoProductoEnologicoRepository.existsById(id)) throw new EntityNotFoundException("TipoProductoEnologico no encontrado: " + id);
        tipoProductoEnologicoRepository.deleteById(id);
    }

    // --- TipoMaterialAuxiliar ---

    @Override public Page<CatalogoResponse> findAllTiposMaterialAuxiliar(Pageable pageable) {
        return tipoMaterialAuxiliarRepository.findAll(pageable).map(CatalogoResponse::from);
    }
    @Override public CatalogoResponse findTipoMaterialAuxiliarById(Long id) {
        return CatalogoResponse.from(tipoMaterialAuxiliarRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("TipoMaterialAuxiliar no encontrado: " + id)));
    }
    @Override @Transactional public CatalogoResponse createTipoMaterialAuxiliar(String nombre) {
        var tipo = new TipoMaterialAuxiliar(); tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoMaterialAuxiliarRepository.save(tipo));
    }
    @Override @Transactional public CatalogoResponse updateTipoMaterialAuxiliar(Long id, String nombre) {
        var tipo = tipoMaterialAuxiliarRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("TipoMaterialAuxiliar no encontrado: " + id));
        tipo.setNombre(nombre);
        return CatalogoResponse.from(tipoMaterialAuxiliarRepository.save(tipo));
    }
    @Override @Transactional public void deleteTipoMaterialAuxiliar(Long id) {
        if (!tipoMaterialAuxiliarRepository.existsById(id)) throw new EntityNotFoundException("TipoMaterialAuxiliar no encontrado: " + id);
        tipoMaterialAuxiliarRepository.deleteById(id);
    }
}
