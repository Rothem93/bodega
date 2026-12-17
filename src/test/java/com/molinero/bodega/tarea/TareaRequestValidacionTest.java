package com.molinero.bodega.tarea;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class TareaRequestValidacionTest {

    private static ValidatorFactory factory;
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

    @ParameterizedTest
    @EnumSource(value = TipoTarea.class, names = {"VACIADO", "LIMPIADO", "QUIMICOS_CONTROLES"})
    void tareasDeBarrica_sinBarrica_seRechazan(TipoTarea tipo) {
        var errores = errores(tareaDeBarrica(tipo, null));

        assertThat(errores).containsOnlyKeys("barricaId");
        assertThat(errores.get("barricaId")).contains(tipo.name());
    }

    @ParameterizedTest
    @EnumSource(value = TipoTarea.class, names = {"VACIADO", "LIMPIADO", "QUIMICOS_CONTROLES"})
    void tareasDeBarrica_conBarrica_sonValidas(TipoTarea tipo) {
        assertThat(errores(tareaDeBarrica(tipo, 1L))).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(value = TipoTarea.class, names = {"VACIADO", "LIMPIADO", "QUIMICOS_CONTROLES"})
    void tareasDeBarrica_conVino_seRechazan(TipoTarea tipo) {
        var request = new TareaRequest(tipo, LocalDateTime.now(), 1L, 5L, null, null, null,
                null, null, null, null, null);

        assertThat(errores(request)).containsOnlyKeys("vinoId");
    }

    @Test
    void llenado_sinBarricaNiVino_indicaAmbos() {
        var errores = errores(tareaDeBarrica(TipoTarea.LLENADO, null));

        assertThat(errores).containsOnlyKeys("barricaId", "vinoId");
        assertThat(errores.get("vinoId")).contains("LLENADO");
    }

    @Test
    void embotellado_vacio_indicaTodosLosCamposQueFaltan() {
        var request = new TareaRequest(TipoTarea.EMBOTELLADO, LocalDateTime.now(),
                null, null, null, null, null, null, null, null, null, null);

        assertThat(errores(request)).containsOnlyKeys("barricaId", "vinoId", "cantidadBotellas", "corchoId", "canulaId",
                "etiquetaDelanteraId", "etiquetaTraseraId");
    }

    @Test
    void embotellado_completo_esValido() {
        assertThat(errores(embotellado(null, 24, null))).isEmpty();
    }

    @Test
    void embotellado_conTamanoDeBotella_esValido() {
        assertThat(errores(embotellado(null, 24, new BigDecimal("0.375")))).isEmpty();
    }

    @Test
    void embotellado_sinBarrica_seRechaza() {
        var request = new TareaRequest(TipoTarea.EMBOTELLADO, LocalDateTime.now(), null, 1L,
                null, 24, null, 1L, 1L, 1L, 2L, null);

        assertThat(errores(request)).containsOnlyKeys("barricaId");
    }

    @Test
    void embotellado_conLitros_seRechazaEnVezDeIgnorarlo() {
        var errores = errores(embotellado(new BigDecimal("12"), 24, null));

        assertThat(errores).containsOnlyKeys("litros");
        assertThat(errores.get("litros")).contains("no se usa").contains("EMBOTELLADO");
    }

    @Test
    void llenado_conDatosDeEmbotellado_seRechaza() {
        var request = new TareaRequest(TipoTarea.LLENADO, LocalDateTime.now(), 1L, 5L,
                new BigDecimal("200"), 24, new BigDecimal("0.75"), null, null, null, null, null);

        assertThat(errores(request)).containsOnlyKeys("cantidadBotellas", "litrosPorBotella");
    }

    @Test
    void llenado_conLitros_esValido() {
        var request = new TareaRequest(TipoTarea.LLENADO, LocalDateTime.now(), 1L, 5L,
                new BigDecimal("200"), null, null, null, null, null, null, null);

        assertThat(errores(request)).isEmpty();
    }

    @Test
    void vaciado_conLitros_seRechaza() {
        var request = new TareaRequest(TipoTarea.VACIADO, LocalDateTime.now(), 1L, null,
                new BigDecimal("200"), null, null, null, null, null, null, null);

        assertThat(errores(request)).containsOnlyKeys("litros");
    }

    @Test
    void trasiego_sinDestino_seRechaza() {
        var request = new TareaRequest(TipoTarea.TRASIEGO, LocalDateTime.now(), 1L, null, null, null, null,
                null, null, null, null, null, null);

        assertThat(errores(request)).containsOnlyKeys("barricaDestinoId");
    }

    @Test
    void trasiego_conDestinoYLitros_esValido() {
        var request = new TareaRequest(TipoTarea.TRASIEGO, LocalDateTime.now(), 1L, null, new BigDecimal("100"), null,
                null, null, null, null, null, null, 2L);

        assertThat(errores(request)).isEmpty();
    }

    @Test
    void destinoEnOtroTipo_seRechaza() {
        var request = new TareaRequest(TipoTarea.VACIADO, LocalDateTime.now(), 1L, null, null, null, null,
                null, null, null, null, null, 2L);

        assertThat(errores(request)).containsOnlyKeys("barricaDestinoId");
    }

    @Test
    void fechaPasada_seAcepta_paraEjecutarEnLaSiguientePasada() {
        var request = new TareaRequest(TipoTarea.VACIADO, LocalDateTime.now().minusDays(1),
                1L, null, null, null, null, null, null, null, null, null);

        assertThat(errores(request)).isEmpty();
    }

    private Map<String, String> errores(TareaRequest request) {
        return validator.validate(request).stream()
                .collect(Collectors.toMap(v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage,
                        (a, b) -> a + "; " + b));
    }

    private TareaRequest tareaDeBarrica(TipoTarea tipo, Long barricaId) {
        return new TareaRequest(tipo, LocalDateTime.now(), barricaId, null, null, null, null,
                null, null, null, null, null);
    }

    private TareaRequest embotellado(BigDecimal litros, Integer botellas, BigDecimal litrosPorBotella) {
        return new TareaRequest(TipoTarea.EMBOTELLADO, LocalDateTime.now(), 1L, 1L,
                litros, botellas, litrosPorBotella, 1L, 1L, 1L, 2L, null);
    }
}
