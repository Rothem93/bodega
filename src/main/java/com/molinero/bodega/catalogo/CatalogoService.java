package com.molinero.bodega.catalogo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CatalogoService {

    Page<CatalogoResponse> findAllTiposUva(Pageable pageable);
    CatalogoResponse findTipoUvaById(Long id);
    CatalogoResponse createTipoUva(String nombre);
    CatalogoResponse updateTipoUva(Long id, String nombre);
    void deleteTipoUva(Long id);

    Page<CatalogoResponse> findAllTiposBarrica(Pageable pageable);
    CatalogoResponse findTipoBarricaById(Long id);
    CatalogoResponse createTipoBarrica(String nombre);
    CatalogoResponse updateTipoBarrica(Long id, String nombre);
    void deleteTipoBarrica(Long id);

    Page<CatalogoResponse> findAllTiposCorcho(Pageable pageable);
    CatalogoResponse findTipoCorchoById(Long id);
    CatalogoResponse createTipoCorcho(String nombre);
    CatalogoResponse updateTipoCorcho(Long id, String nombre);
    void deleteTipoCorcho(Long id);

    Page<CatalogoResponse> findAllTiposVino(Pageable pageable);
    CatalogoResponse findTipoVinoById(Long id);
    CatalogoResponse createTipoVino(String nombre);
    CatalogoResponse updateTipoVino(Long id, String nombre);
    void deleteTipoVino(Long id);

    Page<CatalogoResponse> findAllTiposCanula(Pageable pageable);
    CatalogoResponse findTipoCanulaById(Long id);
    CatalogoResponse createTipoCanula(String nombre);
    CatalogoResponse updateTipoCanula(Long id, String nombre);
    void deleteTipoCanula(Long id);

    Page<CatalogoResponse> findAllTiposEtiqueta(Pageable pageable);
    CatalogoResponse findTipoEtiquetaById(Long id);
    CatalogoResponse createTipoEtiqueta(String nombre);
    CatalogoResponse updateTipoEtiqueta(Long id, String nombre);
    void deleteTipoEtiqueta(Long id);

    Page<CatalogoResponse> findAllTiposProductoEnologico(Pageable pageable);
    CatalogoResponse findTipoProductoEnologicoById(Long id);
    CatalogoResponse createTipoProductoEnologico(String nombre);
    CatalogoResponse updateTipoProductoEnologico(Long id, String nombre);
    void deleteTipoProductoEnologico(Long id);

    Page<CatalogoResponse> findAllTiposMaterialAuxiliar(Pageable pageable);
    CatalogoResponse findTipoMaterialAuxiliarById(Long id);
    CatalogoResponse createTipoMaterialAuxiliar(String nombre);
    CatalogoResponse updateTipoMaterialAuxiliar(Long id, String nombre);
    void deleteTipoMaterialAuxiliar(Long id);
}
