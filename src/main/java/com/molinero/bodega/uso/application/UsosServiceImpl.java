package com.molinero.bodega.uso.application;

import com.molinero.bodega.uso.Referenciable;
import com.molinero.bodega.uso.UsoEntidad;
import com.molinero.bodega.uso.UsosService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class UsosServiceImpl implements UsosService {

    private final List<UsoEntidad> usos;

    @Override
    public void comprobarSinUsos(Referenciable entidad, Long id, String nombre) {
        var detalle = usos.stream()
                .map(u -> new Uso(u.registros(), u.contarUsos(entidad, id)))
                .filter(u -> u.cantidad() > 0)
                .map(u -> u.registros() + ": " + u.cantidad())
                .collect(Collectors.joining(", "));
        if (!detalle.isEmpty()) {
            throw new IllegalStateException("No se puede borrar %s '%s': está en uso (%s)"
                    .formatted(entidad.articulo(), nombre, detalle));
        }
    }

    private record Uso(String registros, long cantidad) {
    }
}
