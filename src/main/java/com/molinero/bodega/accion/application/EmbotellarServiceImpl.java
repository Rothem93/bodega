package com.molinero.bodega.accion.application;

import com.molinero.bodega.accion.EmbotellarRequest;
import com.molinero.bodega.accion.EmbotellarService;
import com.molinero.bodega.accion.OpcionBarrica;
import com.molinero.bodega.accion.OpcionTamano;
import com.molinero.bodega.accion.OpcionesEmbotelladoResponse;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.botella.BotellaRequest;
import com.molinero.bodega.botella.BotellaResponse;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.canula.CanulaResponse;
import com.molinero.bodega.canula.CanulaService;
import com.molinero.bodega.corcho.CorchoResponse;
import com.molinero.bodega.corcho.CorchoService;
import com.molinero.bodega.etiqueta.EtiquetaService;
import com.molinero.bodega.etiqueta.PosicionEtiqueta;
import com.molinero.bodega.vino.VinoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.OrigenMovimiento;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EmbotellarServiceImpl implements EmbotellarService {

    private final VinoService vinoService;
    private final BarricaService barricaService;
    private final CorchoService corchoService;
    private final CanulaService canulaService;
    private final EtiquetaService etiquetaService;
    private final BotellaService botellaService;

    @Override
    @Transactional
    public BotellaResponse embotellar(EmbotellarRequest request) {
        var vino = vinoService.findById(request.vinoId());
        var barrica = barricaService.findById(request.barricaId());
        // Tras un vaciado la barrica deja de tener vino, así que tampoco se puede embotellar de ella.
        if (!vino.id().equals(barrica.vinoId())) {
            throw new IllegalStateException("La barrica '%s' no contiene el vino '%s'"
                    .formatted(barrica.nombre(), vino.nombre()));
        }

        comprobarMateriales(request.corchoId(), request.canulaId(),
                request.etiquetaDelanteraId(), request.etiquetaTraseraId());
        var corcho = corchoService.findById(request.corchoId());
        var canula = canulaService.findById(request.canulaId());

        BigDecimal litrosTotales = request.litrosPorBotellaOrDefault()
                .multiply(BigDecimal.valueOf(request.cantidadBotellas()));
        // Todos los movimientos del embotellado llevan la misma referencia, para verlos juntos en el historial.
        var origen = OrigenMovimiento.de(MotivoMovimiento.EMBOTELLADO,
                "%d botellas de '%s' (barrica '%s')".formatted(request.cantidadBotellas(), vino.nombre(), barrica.nombre()));
        barricaService.decrementarCantidad(barrica.id(), litrosTotales, origen);

        corchoService.decrementarCantidad(request.corchoId(), request.cantidadBotellas(), origen);
        canulaService.decrementarCantidad(request.canulaId(), request.cantidadBotellas(), origen);
        etiquetaService.decrementarCantidad(request.etiquetaDelanteraId(), request.cantidadBotellas(), origen);
        etiquetaService.decrementarCantidad(request.etiquetaTraseraId(), request.cantidadBotellas(), origen);

        var botellaRequest = new BotellaRequest(
                LocalDateTime.now(),
                null,
                request.cantidadBotellas(),
                request.vinoId(),
                vino.tipoUvaId(),
                barrica.tipoBarricaId(),
                corcho.tipoCorchoId(),
                vino.tipoVinoId(),
                canula.tipoCanulaId(),
                request.etiquetaDelanteraId(),
                request.etiquetaTraseraId(),
                null,
                barrica.id()
        );
        return botellaService.create(botellaRequest, origen);
    }

    @Override
    public void comprobarMateriales(Long corchoId, Long canulaId, Long etiquetaDelanteraId, Long etiquetaTraseraId) {
        corchoService.findById(corchoId);
        canulaService.findById(canulaId);
        comprobarPosicion(etiquetaDelanteraId, PosicionEtiqueta.DELANTERA);
        comprobarPosicion(etiquetaTraseraId, PosicionEtiqueta.TRASERA);
    }

    /** Una etiqueta trasera en el hueco delantero (o la misma etiqueta en los dos) se rechaza con 409. */
    private void comprobarPosicion(Long etiquetaId, PosicionEtiqueta esperada) {
        var etiqueta = etiquetaService.findById(etiquetaId);
        if (etiqueta.posicion() != esperada) {
            throw new IllegalStateException("La etiqueta '%s' es %s y se ha elegido como %s"
                    .formatted(etiqueta.nombre(), etiqueta.posicion(), esperada));
        }
    }

    @Override
    public OpcionesEmbotelladoResponse calcularOpciones(Long vinoId) {
        var vino = vinoService.findById(vinoId);
        var barricas = barricaService.findByVinoId(vinoId).stream()
                .filter(b -> b.cantidad().compareTo(BigDecimal.ZERO) > 0)
                .map(b -> new OpcionBarrica(b, calcularTamanos(b.cantidad())))
                .toList();

        var corchos = corchoService.findAll(Pageable.unpaged()).getContent().stream()
                .filter(c -> c.cantidad() > 0).toList();

        var canulas = canulaService.findAll(Pageable.unpaged()).getContent().stream()
                .filter(c -> c.cantidad() > 0).toList();

        var etiquetas = etiquetaService.findAll(Pageable.unpaged()).getContent();
        var delanteras = etiquetas.stream()
                .filter(e -> e.posicion() == PosicionEtiqueta.DELANTERA && e.cantidad() > 0).toList();
        var traseras = etiquetas.stream()
                .filter(e -> e.posicion() == PosicionEtiqueta.TRASERA && e.cantidad() > 0).toList();

        return new OpcionesEmbotelladoResponse(vino, barricas, corchos, canulas, delanteras, traseras);
    }

    private List<OpcionTamano> calcularTamanos(BigDecimal litrosDisponibles) {
        record Tamano(String nombre, BigDecimal litros) {}
        var tamanosEstandar = List.of(
                new Tamano("375 ml", new BigDecimal("0.375")),
                new Tamano("500 ml", new BigDecimal("0.500")),
                new Tamano("750 ml", new BigDecimal("0.750")),
                new Tamano("1 L", new BigDecimal("1.000")),
                new Tamano("Magnum (1.5 L)", new BigDecimal("1.500"))
        );

        return tamanosEstandar.stream()
                .map(t -> new OpcionTamano(
                        t.nombre(),
                        t.litros(),
                        litrosDisponibles.divide(t.litros(), 0, RoundingMode.DOWN).intValue()
                ))
                .filter(o -> o.maxBotellas() > 0)
                .toList();
    }
}
