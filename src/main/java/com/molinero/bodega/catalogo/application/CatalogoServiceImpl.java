package com.molinero.bodega.catalogo.application;

import com.molinero.bodega.catalogo.CatalogoResponse;
import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.catalogo.UsoCatalogo;
import com.molinero.bodega.catalogo.domain.*;
import com.molinero.bodega.catalogo.infrastructure.persistence.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
public class CatalogoServiceImpl implements CatalogoService {

    /** Repositorio y constructor de la entidad de cada catálogo. */
    private record Tabla(TipoRepository<TipoBase> repositorio, Supplier<TipoBase> nuevo) {
    }

    private final Map<TipoCatalogo, Tabla> tablas = new EnumMap<>(TipoCatalogo.class);
    private final List<UsoCatalogo> usos;

    public CatalogoServiceImpl(TipoUvaRepository uva, TipoVinoRepository vino, TipoBarricaRepository barrica,
                               TipoCorchoRepository corcho, TipoCanulaRepository canula,
                               TipoEtiquetaRepository etiqueta, TipoProductoEnologicoRepository productoEnologico,
                               TipoMaterialAuxiliarRepository materialAuxiliar, List<UsoCatalogo> usos) {
        registrar(TipoCatalogo.UVA, uva, TipoUva::new);
        registrar(TipoCatalogo.VINO, vino, TipoVino::new);
        registrar(TipoCatalogo.BARRICA, barrica, TipoBarrica::new);
        registrar(TipoCatalogo.CORCHO, corcho, TipoCorcho::new);
        registrar(TipoCatalogo.CANULA, canula, TipoCanula::new);
        registrar(TipoCatalogo.ETIQUETA, etiqueta, TipoEtiqueta::new);
        registrar(TipoCatalogo.PRODUCTO_ENOLOGICO, productoEnologico, TipoProductoEnologico::new);
        registrar(TipoCatalogo.MATERIAL_AUXILIAR, materialAuxiliar, TipoMaterialAuxiliar::new);
        this.usos = usos;
    }

    @SuppressWarnings("unchecked")
    private <T extends TipoBase> void registrar(TipoCatalogo catalogo, TipoRepository<T> repositorio,
                                                Supplier<T> nuevo) {
        // Seguro: cada repositorio solo recibe entidades creadas con su propio constructor.
        tablas.put(catalogo, new Tabla((TipoRepository<TipoBase>) repositorio, nuevo::get));
    }

    @Override
    public Page<CatalogoResponse> findAll(TipoCatalogo catalogo, Pageable pageable) {
        return tabla(catalogo).repositorio().findAll(pageable).map(CatalogoResponse::from);
    }

    @Override
    public CatalogoResponse findById(TipoCatalogo catalogo, Long id) {
        return CatalogoResponse.from(entidad(catalogo, id));
    }

    @Override
    @Transactional
    public CatalogoResponse create(TipoCatalogo catalogo, String nombre) {
        var tabla = tabla(catalogo);
        if (tabla.repositorio().existsByNombreIgnoreCase(nombre.strip())) {
            throw repetido(catalogo, nombre);
        }
        var tipo = tabla.nuevo().get();
        tipo.setNombre(nombre.strip());
        return CatalogoResponse.from(tabla.repositorio().save(tipo));
    }

    @Override
    @Transactional
    public CatalogoResponse update(TipoCatalogo catalogo, Long id, String nombre) {
        var tipo = entidad(catalogo, id);
        if (tabla(catalogo).repositorio().existsByNombreIgnoreCaseAndIdNot(nombre.strip(), id)) {
            throw repetido(catalogo, nombre);
        }
        tipo.setNombre(nombre.strip());
        return CatalogoResponse.from(tabla(catalogo).repositorio().save(tipo));
    }

    @Override
    @Transactional
    public void delete(TipoCatalogo catalogo, Long id) {
        var tipo = entidad(catalogo, id);
        var enUso = usos.stream()
                .map(uso -> Map.entry(uso.registros(), uso.contarUsos(catalogo, id)))
                .filter(e -> e.getValue() > 0)
                .map(e -> e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining(", "));
        if (!enUso.isEmpty()) {
            throw new IllegalStateException("No se puede borrar '%s': está en uso (%s)".formatted(tipo.getNombre(), enUso));
        }
        tabla(catalogo).repositorio().delete(tipo);
    }

    /** Sin mayúsculas ni espacios de diferencia: "tinto" y " Tinto" son el mismo tipo. */
    private static IllegalStateException repetido(TipoCatalogo catalogo, String nombre) {
        return new IllegalStateException("%s: ya existe '%s'".formatted(catalogo.nombre(), nombre.strip()));
    }

    private Tabla tabla(TipoCatalogo catalogo) {
        return tablas.get(catalogo);
    }

    private TipoBase entidad(TipoCatalogo catalogo, Long id) {
        return tabla(catalogo).repositorio().findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "%s: no existe el id %d".formatted(catalogo.nombre(), id)));
    }
}
