package com.molinero.bodega;

import com.molinero.bodega.accion.EmbotellarRequest;
import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.botella.BotellaRequest;
import com.molinero.bodega.canula.CanulaRequest;
import com.molinero.bodega.corcho.CorchoRequest;
import com.molinero.bodega.etiqueta.EtiquetaRequest;
import com.molinero.bodega.etiqueta.PosicionEtiqueta;
import com.molinero.bodega.material_auxiliar.MaterialAuxiliarRequest;
import com.molinero.bodega.producto_enologico.ProductoEnologicoRequest;
import com.molinero.bodega.tarea.TareaRequest;
import com.molinero.bodega.tarea.TipoTarea;
import com.molinero.bodega.venta.VentaRequest;
import com.molinero.bodega.vino.VinoRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Las cantidades, precios y umbrales negativos se rechazan antes de llegar a los servicios: un valor negativo
 * en un descuento de stock pasaría la comprobación de "stock insuficiente" y aumentaría el stock.
 */
class ValidacionCantidadesTest {

    private static jakarta.validation.ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void crearValidador() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void cerrarValidador() {
        factory.close();
    }

    static Stream<Arguments> peticionesInvalidas() {
        return Stream.of(
                Arguments.of(new VentaRequest(1L, -5, new BigDecimal("10"), null), "cantidad"),
                Arguments.of(new VentaRequest(1L, 0, new BigDecimal("10"), null), "cantidad"),
                Arguments.of(new VentaRequest(1L, 1, new BigDecimal("-1"), null), "precioUnitario"),
                Arguments.of(embotellar(new BigDecimal("-0.75")), "litrosPorBotella"),
                Arguments.of(embotellar(BigDecimal.ZERO), "litrosPorBotella"),
                Arguments.of(barrica("-225", "0", null, null), "capacidad"),
                Arguments.of(barrica("225", "-1", null, null), "cantidad"),
                Arguments.of(barrica("225", "0", "-12", null), "graduacion"),
                Arguments.of(barrica("225", "0", null, "-10"), "umbralWarning"),
                Arguments.of(botella(-1), "cantidad"),
                Arguments.of(new CorchoRequest("Corcho", -1, null, null, null), "cantidad"),
                Arguments.of(new CorchoRequest("Corcho", 1, -1, null, null), "umbralWarning"),
                Arguments.of(new CanulaRequest("Cánula", -1, null, null, null), "cantidad"),
                Arguments.of(new CanulaRequest("Cánula", 1, -1, null, null), "umbralWarning"),
                Arguments.of(new EtiquetaRequest("Etiqueta", -1, null, PosicionEtiqueta.DELANTERA, null, null), "cantidad"),
                Arguments.of(new EtiquetaRequest("Etiqueta", 1, -1, PosicionEtiqueta.DELANTERA, null, null), "umbralWarning"),
                Arguments.of(new MaterialAuxiliarRequest("Material", -1, null, null, null), "cantidad"),
                Arguments.of(new MaterialAuxiliarRequest("Material", 1, -1, null, null), "umbralWarning"),
                Arguments.of(new ProductoEnologicoRequest("Producto", BigDecimal.valueOf(-1), null, null, null, null), "cantidad"),
                Arguments.of(new ProductoEnologicoRequest("Producto", BigDecimal.ONE, null, BigDecimal.valueOf(-1), null, null), "umbralWarning"),
                Arguments.of(new VinoRequest("Vino", null, new BigDecimal("-1"), null, null, null, null), "coste"),
                Arguments.of(llenado(new BigDecimal("-200")), "litros"),
                Arguments.of(llenado(BigDecimal.ZERO), "litros"),
                Arguments.of(embotelladoProgramado(-6, null), "cantidadBotellas"),
                Arguments.of(embotelladoProgramado(0, null), "cantidadBotellas"),
                Arguments.of(embotelladoProgramado(6, new BigDecimal("-0.75")), "litrosPorBotella")
        );
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("peticionesInvalidas")
    void rechazaValoresNoValidos(Object peticion, String campo) {
        assertThat(camposConError(peticion)).containsExactly(campo);
    }

    @Test
    void aceptaCerosDondeTienenSentido() {
        assertThat(camposConError(new VentaRequest(1L, 1, BigDecimal.ZERO, "Regalo"))).isEmpty();
        assertThat(camposConError(barrica("225", "0", "0", "0"))).isEmpty();
        assertThat(camposConError(botella(0))).isEmpty();
        assertThat(camposConError(new CorchoRequest("Corcho", 0, 0, null, null))).isEmpty();
        assertThat(camposConError(new VinoRequest("Vino", null, BigDecimal.ZERO, null, null, null, null))).isEmpty();
    }

    @Test
    void aceptaOpcionalesSinValor() {
        assertThat(camposConError(embotellar(null))).isEmpty();
        assertThat(camposConError(llenado(null))).isEmpty();
        assertThat(camposConError(embotelladoProgramado(6, null))).isEmpty();
    }

    private static Set<String> camposConError(Object peticion) {
        return validator.validate(peticion).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    private static EmbotellarRequest embotellar(BigDecimal litrosPorBotella) {
        return new EmbotellarRequest(1L, 10L, 10, 1L, 1L, 1L, 2L, litrosPorBotella);
    }

    private static BarricaRequest barrica(String capacidad, String cantidad, String graduacion, String umbral) {
        return new BarricaRequest("Barrica", new BigDecimal(capacidad), new BigDecimal(cantidad), null, null,
                graduacion == null ? null : new BigDecimal(graduacion),
                umbral == null ? null : new BigDecimal(umbral), null, null, null);
    }

    private static BotellaRequest botella(int cantidad) {
        return new BotellaRequest(null, null, cantidad, null, null, null, null, null, null, null, null, null);
    }

    private static TareaRequest llenado(BigDecimal litros) {
        return new TareaRequest(TipoTarea.LLENADO, LocalDateTime.now(), 1L, 5L, litros, null, null,
                null, null, null, null, null);
    }

    private static TareaRequest embotelladoProgramado(int botellas, BigDecimal litrosPorBotella) {
        return new TareaRequest(TipoTarea.EMBOTELLADO, LocalDateTime.now(), 1L, 1L, null, botellas, litrosPorBotella,
                1L, 1L, 1L, 2L, null);
    }
}
