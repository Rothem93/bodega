package com.molinero.bodega.vino;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;

public interface VinoService {
    Page<VinoResponse> findAll(Pageable pageable);
    VinoResponse findById(Long id);
    /** Los vinos que existan de esos ids; los que no, se omiten. */
    List<VinoResponse> findAllById(Collection<Long> ids);
    VinoResponse findByCodigoBarras(String codigoBarras);
    VinoResponse create(VinoRequest request);
    VinoResponse update(Long id, VinoRequest request);
    void delete(Long id);

    /** De qué vinos se compone un vino de coupage, de más a menos litros; vacía si no es una mezcla. */
    List<ComponenteVino> composicion(Long vinoId);

    /**
     * Suma litros a la composición de un vino (un coupage, o más vino de los mismos orígenes en otro coupage). Un
     * componente que sea el propio vino se ignora. 404 si algún vino no existe.
     */
    void sumarComposicion(Long vinoId, List<ComponenteVino> componentes);
}
