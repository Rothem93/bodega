package com.molinero.bodega.barrica;

import com.molinero.bodega.codigobarras.TipoCodigo;
import com.molinero.bodega.escaneo.EtiquetasCodigoRequest;
import com.molinero.bodega.escaneo.infrastructure.web.EscaneoController;
import com.molinero.bodega.vino.VinoRequest;
import com.molinero.bodega.vino.VinoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Depósitos y tinas en el módulo barrica: se comportan como una barrica y se distinguen por su tipo. */
@SpringBootTest(properties = "bodega.scheduler.intervalo-ms=3600000")
@Transactional
class RecipienteIntegrationTest {

    @Autowired private BarricaService barricaService;
    @Autowired private VinoService vinoService;
    @Autowired private EscaneoController escaneoController;

    @Test
    void sinTipo_esUnaBarrica() {
        var barrica = barricaService.create(recipiente("B-1", "225", null, null));

        assertThat(barrica.tipoRecipiente()).isEqualTo(TipoRecipiente.BARRICA);
    }

    @Test
    void deposito_seLlenaYVaciaComoUnaBarrica() {
        var vino = vinoService.create(new VinoRequest("Tempranillo", null, BigDecimal.TEN, null, null, null, null));
        var deposito = barricaService.create(recipiente("D-1", "5000", TipoRecipiente.DEPOSITO, null));

        barricaService.llenar(deposito.id(), new BigDecimal("4000"), vino.id(), "Prueba");
        assertThat(barricaService.findById(deposito.id()).cantidad()).isEqualByComparingTo("4000");
        assertThat(barricaService.findByVinoId(vino.id())).extracting(BarricaResponse::id).containsExactly(deposito.id());

        barricaService.vaciar(deposito.id(), "Prueba");
        assertThat(barricaService.findById(deposito.id()).vinoId()).isNull();
    }

    @Test
    void filtroPorTipo() {
        var barrica = barricaService.create(recipiente("B-2", "225", TipoRecipiente.BARRICA, null));
        var tina = barricaService.create(recipiente("T-1", "1500", TipoRecipiente.TINA, null));

        var tinas = barricaService.findAll(PageRequest.of(0, 100), TipoRecipiente.TINA).getContent();
        var todos = barricaService.findAll(PageRequest.of(0, 100), null).getContent();

        assertThat(tinas).extracting(BarricaResponse::id).containsExactly(tina.id());
        assertThat(todos).extracting(BarricaResponse::id).contains(barrica.id(), tina.id());
    }

    @Test
    void tipoDeBarricaEnUnDeposito_seRechaza() {
        assertThatThrownBy(() -> barricaService.create(recipiente("D-2", "5000", TipoRecipiente.DEPOSITO, 1L)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("solo se indica en las barricas");
    }

    @Test
    void editarSinTipo_conservaElDeLaFicha() {
        // La app móvil anterior a los recipientes no envía el tipo.
        var deposito = barricaService.create(recipiente("D-3", "5000", TipoRecipiente.DEPOSITO, null));

        var editado = barricaService.update(deposito.id(), recipiente("D-3 nuevo", "5000", null, null));

        assertThat(editado.tipoRecipiente()).isEqualTo(TipoRecipiente.DEPOSITO);
        assertThat(editado.nombre()).isEqualTo("D-3 nuevo");
    }

    @Test
    void pegatinaDeDeposito_diceElTipo() {
        var deposito = barricaService.create(recipiente("D-4", "5000.000", TipoRecipiente.DEPOSITO, null));

        var etiqueta = escaneoController.etiquetas(new EtiquetasCodigoRequest(TipoCodigo.BARRICA, List.of(deposito.id())));

        assertThat(etiqueta.getFirst().detalle()).isEqualTo("Depósito · 5000 L");
    }

    private static BarricaRequest recipiente(String nombre, String capacidad, TipoRecipiente tipo, Long tipoBarricaId) {
        return new BarricaRequest(nombre, new BigDecimal(capacidad), BigDecimal.ZERO, null, null, null, null,
                tipoBarricaId, null, null, tipo);
    }
}
