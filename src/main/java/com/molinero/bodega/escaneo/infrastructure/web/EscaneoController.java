package com.molinero.bodega.escaneo.infrastructure.web;

import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.escaneo.AsociarCodigoRequest;
import com.molinero.bodega.escaneo.EscaneoResponse;
import com.molinero.bodega.escaneo.EtiquetaCodigoResponse;
import com.molinero.bodega.escaneo.EtiquetasCodigoRequest;
import com.molinero.bodega.escaneo.application.EtiquetasCodigo;
import com.molinero.bodega.escaneo.application.ResolutorEntidades;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/escaneo")
@RequiredArgsConstructor
public class EscaneoController {

    private final CodigoBarrasService codigoBarrasService;
    private final ResolutorEntidades resolutor;
    private final EtiquetasCodigo etiquetasCodigo;

    /**
     * Resuelve el código con una consulta al registro común y carga la entidad a la que apunta. Antes probaba hasta
     * nueve tablas seguidas, usando la excepción de "no encontrado" para pasar a la siguiente.
     */
    @GetMapping("/{codigoBarras}")
    public EscaneoResponse escanear(@PathVariable String codigoBarras) {
        var asignado = codigoBarrasService.buscar(codigoBarras)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No se encontró ningún elemento con código de barras: " + codigoBarras));
        return resolutor.resolver(asignado.tipo(), asignado.entidadId());
    }

    /**
     * Datos para imprimir las pegatinas de varias fichas de un tipo. Las que no tienen código reciben uno generado
     * ({@code COR-000012}), así que cambia datos: es POST. 404 si alguna ficha no existe.
     */
    @PostMapping("/etiquetas")
    public List<EtiquetaCodigoResponse> etiquetas(@Valid @RequestBody EtiquetasCodigoRequest request) {
        return etiquetasCodigo.preparar(request.tipo(), request.ids());
    }

    /** Recepción de un paquete cuyo material ya tiene ficha sin código. 409 si la ficha o el código ya están asignados. */
    @PostMapping("/asociar")
    public EscaneoResponse asociar(@Valid @RequestBody AsociarCodigoRequest request) {
        etiquetasCodigo.asociar(request.tipo(), request.entidadId(), request.codigo());
        return resolutor.resolver(request.tipo(), request.entidadId());
    }
}
