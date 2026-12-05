package com.molinero.bodega.producto_enologico.application;

import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.producto_enologico.*;
import com.molinero.bodega.producto_enologico.domain.ProductoEnologico;
import com.molinero.bodega.producto_enologico.infrastructure.persistence.ProductoEnologicoRepository;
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

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;

@Service @RequiredArgsConstructor
public class ProductoEnologicoServiceImpl implements ProductoEnologicoService {
    private final ProductoEnologicoRepository repository;
    private final CodigoBarrasService codigos;
    private final CatalogoService catalogo;
    private final MovimientoService movimientos;

    @Override public Page<ProductoEnologicoResponse> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(ProductoEnologicoResponse::from);
    }
    @Override public ProductoEnologicoResponse findById(Long id) { return ProductoEnologicoResponse.from(entity(id)); }
    @Override public ProductoEnologicoResponse findByCodigoBarras(String cb) {
        return ProductoEnologicoResponse.from(repository.findByCodigoBarras(cb)
                .orElseThrow(() -> new EntityNotFoundException("Producto enológico no encontrado con código de barras: " + cb)));
    }
    @Override @Transactional public ProductoEnologicoResponse create(ProductoEnologicoRequest r) {
        var nuevo = new ProductoEnologico(); map(nuevo, r);
        var guardado = registrar(repository.save(nuevo));
        apuntar(guardado, 0, OrigenMovimiento.de(MotivoMovimiento.ALTA));
        return ProductoEnologicoResponse.from(guardado);
    }
    @Override @Transactional public ProductoEnologicoResponse update(Long id, ProductoEnologicoRequest r, Long version) {
        var actual = entity(id);
        VersionDesfasadaException.comprobar(version, actual.getVersion(), "El producto enológico '%s'".formatted(actual.getNombre()));
        int anterior = actual.getCantidad();
        map(actual, r);
        var guardado = registrar(repository.saveAndFlush(actual));
        apuntar(guardado, anterior, OrigenMovimiento.de(MotivoMovimiento.EDICION));
        return ProductoEnologicoResponse.from(guardado);
    }
    @Override @Transactional public void delete(Long id) {
        if (!repository.existsById(id)) throw new EntityNotFoundException("Producto enológico no encontrado: " + id);
        repository.deleteById(id); codigos.liberar(TipoCodigo.PRODUCTO_ENOLOGICO, id);
    }
    @Override public List<ProductoEnologicoResponse> findBajoUmbral() {
        return repository.findBajoUmbral().stream().map(ProductoEnologicoResponse::from).toList();
    }
    @Override public List<ProductoEnologicoResponse> findCaducados() {
        return repository.findCaducados(LocalDate.now()).stream().map(ProductoEnologicoResponse::from).toList();
    }
    @Override public List<ProductoEnologicoResponse> findProximosACaducar(int dias) {
        var hoy = LocalDate.now();
        return repository.findProximosACaducar(hoy, hoy.plusDays(dias)).stream().map(ProductoEnologicoResponse::from).toList();
    }

    @Override @Transactional public void decrementarCantidad(Long id, int cantidad, OrigenMovimiento origen) {
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser positiva: " + cantidad);
        var actual = entity(id); int anterior = actual.getCantidad(); int nuevo = anterior - cantidad;
        if (nuevo < 0) throw new IllegalStateException("Stock insuficiente de producto enológico '%s' (disponible: %d, solicitado: %d)".formatted(actual.getNombre(), anterior, cantidad));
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
    private void cambiar(ProductoEnologico entidad, int nuevo, OrigenMovimiento origen) {
        int anterior = entidad.getCantidad();
        entidad.setCantidad(nuevo);
        apuntar(repository.saveAndFlush(entidad), anterior, origen);
    }

    private void apuntar(ProductoEnologico entidad, int anterior, OrigenMovimiento origen) {
        movimientos.registrar(TipoStock.PRODUCTO_ENOLOGICO, entidad.getId(), BigDecimal.valueOf(entidad.getCantidad() - anterior),
                BigDecimal.valueOf(entidad.getCantidad()), origen);
    }

    private ProductoEnologico entity(Long id) {
        return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Producto enológico no encontrado: " + id));
    }
    private void map(ProductoEnologico p, ProductoEnologicoRequest r) {
        p.setNombre(r.nombre()); p.setCantidad(r.cantidad()); p.setFechaCaducidad(r.fechaCaducidad());
        p.setUmbralWarning(r.umbralWarning()); catalogo.comprobarExiste(TipoCatalogo.PRODUCTO_ENOLOGICO, r.tipoProductoEnologicoId()); p.setTipoProductoEnologicoId(r.tipoProductoEnologicoId());
        p.setCodigoBarras(codigos.reservar(TipoCodigo.PRODUCTO_ENOLOGICO, p.getId(), r.codigoBarras()));
    }

    /** Apunta el código de barras de la entidad ya guardada (y con id) en el registro común. */
    private ProductoEnologico registrar(ProductoEnologico entidad) {
        codigos.registrar(TipoCodigo.PRODUCTO_ENOLOGICO, entidad.getId(), entidad.getCodigoBarras());
        return entidad;
    }
}
