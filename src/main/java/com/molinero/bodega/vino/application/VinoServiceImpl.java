package com.molinero.bodega.vino.application;

import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsosService;
import com.molinero.bodega.vino.*;
import com.molinero.bodega.vino.domain.Vino;
import com.molinero.bodega.vino.infrastructure.persistence.VinoRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.lote.LoteService;
import java.util.Collection;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Service @RequiredArgsConstructor
public class VinoServiceImpl implements VinoService {
    private final VinoRepository vinoRepository;
    private final CodigoBarrasService codigos;
    private final UsosService usos;
    private final CatalogoService catalogo;
    private final LoteService lotes;

    @Override public Page<VinoResponse> findAll(Pageable p) { return vinoRepository.findAll(p).map(VinoResponse::from); }
    @Override public VinoResponse findById(Long id) { return VinoResponse.from(entity(id)); }
    @Override public List<VinoResponse> findAllById(Collection<Long> ids) { return vinoRepository.findAllById(ids).stream().map(VinoResponse::from).toList(); }
    @Override public VinoResponse findByCodigoBarras(String cb) {
        return VinoResponse.from(vinoRepository.findByCodigoBarras(cb).orElseThrow(() -> new EntityNotFoundException("Vino no encontrado con código de barras: " + cb)));
    }
    @Override @Transactional public VinoResponse create(VinoRequest r) {
        var v = new Vino(); map(v, r);
        return VinoResponse.from(registrar(vinoRepository.save(v)));
    }
    @Override @Transactional public VinoResponse update(Long id, VinoRequest r) {
        var v = entity(id); map(v, r);
        return VinoResponse.from(registrar(vinoRepository.save(v)));
    }
    private void map(Vino v, VinoRequest r) {
        // Lanzan EntityNotFoundException (404) si el tipo o el lote no existen; antes se guardaba el id suelto.
        catalogo.comprobarExiste(TipoCatalogo.UVA, r.tipoUvaId());
        catalogo.comprobarExiste(TipoCatalogo.VINO, r.tipoVinoId());
        if (r.loteId() != null) lotes.findById(r.loteId());
        v.setNombre(r.nombre()); v.setDescripcion(r.descripcion()); v.setCoste(r.coste());
        v.setTipoUvaId(r.tipoUvaId()); v.setTipoVinoId(r.tipoVinoId()); v.setLoteId(r.loteId()); v.setMesesCrianza(r.mesesCrianza()); v.setCodigoBarras(codigos.reservar(TipoCodigo.VINO, v.getId(), r.codigoBarras()));
    }
    @Override @Transactional public void delete(Long id) {
        var vino = entity(id);
        usos.comprobarSinUsos(Referenciable.VINO, id, vino.getNombre());  // barricas, botellas y tareas pendientes
        vinoRepository.delete(vino); codigos.liberar(TipoCodigo.VINO, id);
    }
    @Override public List<ComponenteVino> composicion(Long vinoId) {
        return entity(vinoId).getComposicion().entrySet().stream()
                .map(e -> new ComponenteVino(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(ComponenteVino::litros).reversed().thenComparing(ComponenteVino::vinoId))
                .toList();
    }
    @Override @Transactional public void sumarComposicion(Long vinoId, List<ComponenteVino> componentes) {
        var vino = entity(vinoId);
        for (var c : componentes) {
            if (c.vinoId().equals(vinoId)) continue;
            entity(c.vinoId()); // 404 si no existe
            vino.getComposicion().merge(c.vinoId(), c.litros(), BigDecimal::add);
        }
        vinoRepository.save(vino);
    }
    private Vino entity(Long id) { return vinoRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Vino no encontrado: " + id)); }

    /** Apunta el código de barras de la entidad ya guardada (y con id) en el registro común. */
    private Vino registrar(Vino entidad) {
        codigos.registrar(TipoCodigo.VINO, entidad.getId(), entidad.getCodigoBarras());
        return entidad;
    }
}
