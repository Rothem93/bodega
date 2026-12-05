package com.molinero.bodega.codigobarras;

import com.molinero.bodega.corcho.CorchoRequest;
import com.molinero.bodega.corcho.CorchoService;
import com.molinero.bodega.escaneo.infrastructure.web.EscaneoController;
import com.molinero.bodega.vino.VinoRequest;
import com.molinero.bodega.vino.VinoService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class CodigoBarrasIntegrationTest {

    @Autowired private CorchoService corchoService;
    @Autowired private VinoService vinoService;
    @Autowired private EscaneoController escaneoController;

    @Test
    void codigoDeOtraTabla_seRechazaAlGuardar() {
        var corcho = corchoService.create(corcho("C-001"));

        assertThatThrownBy(() -> vinoService.create(vino("C-001")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("'C-001'")
                .hasMessageContaining("corcho #" + corcho.id());
    }

    @Test
    void escaneo_resuelveElTipoYLaEntidad() {
        var vino = vinoService.create(vino("V-001"));

        var resultado = escaneoController.escanear("V-001");

        assertThat(resultado.tipo()).isEqualTo("vino");
        assertThat(resultado.id()).isEqualTo(vino.id());
        assertThat(resultado.nombre()).isEqualTo("Rioja");
    }

    @Test
    void cambiarElCodigo_liberaElAnterior() {
        var corcho = corchoService.create(corcho("C-010"));

        corchoService.update(corcho.id(), corcho("C-011"));

        assertThat(escaneoController.escanear("C-011").id()).isEqualTo(corcho.id());
        assertThat(vinoService.create(vino("C-010")).codigoBarras()).isEqualTo("C-010");
    }

    @Test
    void editarSinCambiarElCodigo_noChocaConsigoMismo() {
        var corcho = corchoService.create(corcho("C-020"));

        var editado = corchoService.update(corcho.id(), corcho("C-020"));

        assertThat(editado.codigoBarras()).isEqualTo("C-020");
    }

    @Test
    void borrar_liberaElCodigo() {
        var corcho = corchoService.create(corcho("C-030"));

        corchoService.delete(corcho.id());

        assertThatThrownBy(() -> escaneoController.escanear("C-030")).isInstanceOf(EntityNotFoundException.class);
        assertThat(vinoService.create(vino("C-030")).codigoBarras()).isEqualTo("C-030");
    }

    @Test
    void codigoEnBlanco_seGuardaComoNuloYNoChoca() {
        // Antes dos entidades de la misma tabla con código "" chocaban con la restricción única.
        var a = corchoService.create(corcho("  "));
        var b = corchoService.create(corcho(""));

        assertThat(a.codigoBarras()).isNull();
        assertThat(b.codigoBarras()).isNull();
    }

    @Test
    void codigoConEspacios_seNormaliza() {
        var corcho = corchoService.create(corcho(" C-040 "));

        assertThat(corcho.codigoBarras()).isEqualTo("C-040");
        assertThat(escaneoController.escanear("C-040").id()).isEqualTo(corcho.id());
    }

    @Test
    void codigoDesconocido_da404() {
        assertThatThrownBy(() -> escaneoController.escanear("NO-EXISTE"))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("NO-EXISTE");
    }

    private static CorchoRequest corcho(String codigo) {
        return new CorchoRequest("Corcho natural", 10, null, null, codigo);
    }

    private static VinoRequest vino(String codigo) {
        return new VinoRequest("Rioja", null, BigDecimal.TEN, null, null, null, codigo);
    }
}
