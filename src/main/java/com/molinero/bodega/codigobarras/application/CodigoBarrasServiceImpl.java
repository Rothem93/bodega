package com.molinero.bodega.codigobarras.application;

import com.molinero.bodega.codigobarras.CodigoAsignado;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.codigobarras.domain.CodigoBarras;
import com.molinero.bodega.codigobarras.infrastructure.persistence.CodigoBarrasRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class CodigoBarrasServiceImpl implements CodigoBarrasService {

    private final CodigoBarrasRepository repository;

    @Override
    public String reservar(TipoCodigo tipo, Long id, String codigo) {
        var normalizado = normalizar(codigo);
        if (normalizado != null) {
            // Un BOT-000123 puesto a mano chocaría con el que se genere para la botella 123.
            if (normalizado.toUpperCase().startsWith(PREFIJO_BOTELLA)
                    && !(tipo == TipoCodigo.BOTELLA && id != null && normalizado.equals(CodigoBarrasService.codigoBotella(id)))) {
                throw new IllegalStateException("Los códigos que empiezan por '%s' se reservan para los que se generan para las botellas"
                        .formatted(PREFIJO_BOTELLA));
            }
            repository.findByCodigo(normalizado)
                    .filter(existente -> !esDe(existente, tipo, id))
                    .ifPresent(existente -> {
                        throw new IllegalStateException("El código de barras '%s' ya está asignado a %s #%d"
                                .formatted(normalizado, nombre(existente.getTipo()), existente.getEntidadId()));
                    });
        }
        return normalizado;
    }

    @Override
    @Transactional
    public void registrar(TipoCodigo tipo, Long id, String codigo) {
        var normalizado = reservar(tipo, id, codigo);
        var actual = repository.findByTipoAndEntidadId(tipo, id);
        if (normalizado == null) {
            actual.ifPresent(repository::delete);
            return;
        }
        var registro = actual.orElseGet(() -> {
            var nuevo = new CodigoBarras();
            nuevo.setTipo(tipo);
            nuevo.setEntidadId(id);
            return nuevo;
        });
        registro.setCodigo(normalizado);
        // flush para que una carrera con otra petición choque aquí, con la restricción única, y no al confirmar.
        repository.saveAndFlush(registro);
    }

    @Override
    @Transactional
    public void liberar(TipoCodigo tipo, Long id) {
        repository.findByTipoAndEntidadId(tipo, id).ifPresent(repository::delete);
    }

    @Override
    @Transactional
    public String asegurar(TipoCodigo tipo, Long id, String codigoActual, Consumer<String> guardar) {
        var actual = normalizar(codigoActual);
        if (actual != null) {
            return actual;
        }
        var base = CodigoBarrasService.codigoGenerado(tipo, id);
        var codigo = base;
        for (int sufijo = 2; repository.findByCodigo(codigo).filter(c -> !esDe(c, tipo, id)).isPresent(); sufijo++) {
            codigo = base + "-" + sufijo;
        }
        guardar.accept(codigo);
        registrar(tipo, id, codigo);
        return codigo;
    }

    @Override
    @Transactional
    public void asociar(TipoCodigo tipo, Long id, String codigoActual, String codigo, Consumer<String> guardar) {
        var actual = normalizar(codigoActual);
        if (actual != null) {
            throw new IllegalStateException("La ficha ya tiene el código '%s': solo un administrador puede cambiarlo"
                    .formatted(actual));
        }
        var nuevo = reservar(tipo, id, codigo);
        guardar.accept(nuevo);
        registrar(tipo, id, nuevo);
    }

    @Override
    public Optional<CodigoAsignado> buscar(String codigo) {
        var normalizado = normalizar(codigo);
        if (normalizado == null) {
            return Optional.empty();
        }
        return repository.findByCodigo(normalizado)
                .map(c -> new CodigoAsignado(c.getCodigo(), c.getTipo(), c.getEntidadId()));
    }

    private static String normalizar(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return null;
        }
        return codigo.strip();
    }

    private static boolean esDe(CodigoBarras registro, TipoCodigo tipo, Long id) {
        return registro.getTipo() == tipo && id != null && id.equals(registro.getEntidadId());
    }

    private static String nombre(TipoCodigo tipo) {
        return tipo.name().toLowerCase().replace('_', ' ');
    }
}
