package com.molinero.bodega.material_auxiliar.application;

import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.material_auxiliar.*;
import com.molinero.bodega.material_auxiliar.domain.MaterialAuxiliar;
import com.molinero.bodega.material_auxiliar.infrastructure.persistence.MaterialAuxiliarRepository;
import com.molinero.bodega.VersionDesfasadaException;
import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.MovimientoService;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.movimiento.TipoStock;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service @RequiredArgsConstructor
public class MaterialAuxiliarServiceImpl implements MaterialAuxiliarService {
    private final MaterialAuxiliarRepository repository;
    private final CodigoBarrasService codigos;
    private final CatalogoService catalogo;
    private final MovimientoService movimientos;

    @Override public Page<MaterialAuxiliarResponse> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(MaterialAuxiliarResponse::from);
    }
    @Override public MaterialAuxiliarResponse findById(Long id) { return MaterialAuxiliarResponse.from(entity(id)); }
    @Override public MaterialAuxiliarResponse findByCodigoBarras(String cb) {
        return MaterialAuxiliarResponse.from(repository.findByCodigoBarras(cb)
                .orElseThrow(() -> new EntityNotFoundException("Material auxiliar no encontrado con código de barras: " + cb)));
    }
    @Override @Transactional public MaterialAuxiliarResponse create(MaterialAuxiliarRequest r) {
        var nuevo = new MaterialAuxiliar(); map(nuevo, r);
        var guardado = registrar(repository.save(nuevo));
        apuntar(guardado, 0, OrigenMovimiento.de(MotivoMovimiento.ALTA));
        return MaterialAuxiliarResponse.from(guardado);
    }
    @Override @Transactional public MaterialAuxiliarResponse update(Long id, MaterialAuxiliarRequest r, Long version) {
        var actual = entity(id);
        VersionDesfasadaException.comprobar(version, actual.getVersion(), "El material auxiliar '%s'".formatted(actual.getNombre()));
        int anterior = actual.getCantidad();
        map(actual, r);
        var guardado = registrar(repository.saveAndFlush(actual));
        apuntar(guardado, anterior, OrigenMovimiento.de(MotivoMovimiento.EDICION));
        return MaterialAuxiliarResponse.from(guardado);
    }
    @Override @Transactional public void delete(Long id) {
        if (!repository.existsById(id)) throw new EntityNotFoundException("Material auxiliar no encontrado: " + id);
        repository.deleteById(id); codigos.liberar(TipoCodigo.MATERIAL_AUXILIAR, id);
    }
    @Override public List<MaterialAuxiliarResponse> findBajoUmbral() {
        return repository.findBajoUmbral().stream().map(MaterialAuxiliarResponse::from).toList();
    }
    @Override @Transactional public void decrementarCantidad(Long id, int cantidad, OrigenMovimiento origen) {
        // Un valor negativo sumaría stock en vez de restarlo; las peticiones ya lo validan, esto protege las llamadas internas.
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + cantidad);
        var actual = entity(id); int anterior = actual.getCantidad(); int nuevo = anterior - cantidad;
        if (nuevo < 0) throw new IllegalStateException("Stock insuficiente de material auxiliar '%s' (disponible: %d, solicitado: %d)".formatted(actual.getNombre(), anterior, cantidad));
        cambiar(actual, nuevo, origen);
    }
    @Override @Transactional public void incrementarCantidad(Long id, int cantidad, OrigenMovimiento origen) {
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + cantidad);
        var actual = entity(id);
        cambiar(actual, actual.getCantidad() + cantidad, origen);
    }
    @Override @Transactional public void fijarCantidad(Long id, int cantidad, OrigenMovimiento origen) {
        if (cantidad < 0) throw new IllegalArgumentException("La cantidad no puede ser negativa: " + cantidad);
        cambiar(entity(id), cantidad, origen);
    }

    /** Cambia el stock, guarda (falla con 409 si otra operación lo cambió a la vez) y apunta el movimiento. */
    private void cambiar(MaterialAuxiliar entidad, int nuevo, OrigenMovimiento origen) {
        int anterior = entidad.getCantidad();
        entidad.setCantidad(nuevo);
        apuntar(repository.saveAndFlush(entidad), anterior, origen);
    }

    private void apuntar(MaterialAuxiliar entidad, int anterior, OrigenMovimiento origen) {
        movimientos.registrar(TipoStock.MATERIAL_AUXILIAR, entidad.getId(), BigDecimal.valueOf(entidad.getCantidad() - anterior),
                BigDecimal.valueOf(entidad.getCantidad()), origen);
    }

    private MaterialAuxiliar entity(Long id) {
        return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Material auxiliar no encontrado: " + id));
    }
    private void map(MaterialAuxiliar m, MaterialAuxiliarRequest r) {
        m.setNombre(r.nombre()); m.setCantidad(r.cantidad()); m.setUmbralWarning(r.umbralWarning());
        catalogo.comprobarExiste(TipoCatalogo.MATERIAL_AUXILIAR, r.tipoMaterialAuxiliarId()); m.setTipoMaterialAuxiliarId(r.tipoMaterialAuxiliarId()); m.setCodigoBarras(codigos.reservar(TipoCodigo.MATERIAL_AUXILIAR, m.getId(), r.codigoBarras()));
    }

    /** Apunta el código de barras de la entidad ya guardada (y con id) en el registro común. */
    private MaterialAuxiliar registrar(MaterialAuxiliar entidad) {
        codigos.registrar(TipoCodigo.MATERIAL_AUXILIAR, entidad.getId(), entidad.getCodigoBarras());
        return entidad;
    }
}
