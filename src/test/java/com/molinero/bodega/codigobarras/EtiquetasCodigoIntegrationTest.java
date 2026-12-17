package com.molinero.bodega.codigobarras;

import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.corcho.CorchoRequest;
import com.molinero.bodega.corcho.CorchoService;
import com.molinero.bodega.escaneo.EtiquetasCodigoRequest;
import com.molinero.bodega.escaneo.infrastructure.web.EscaneoController;
import com.molinero.bodega.lote.LoteRequest;
import com.molinero.bodega.lote.LoteService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Pegatinas con código: las fichas sin código reciben uno generado, registrado para el escaneo. */
@SpringBootTest(properties = "bodega.scheduler.intervalo-ms=3600000")
@Transactional
class EtiquetasCodigoIntegrationTest {

    @Autowired private CorchoService corchoService;
    @Autowired private BarricaService barricaService;
    @Autowired private LoteService loteService;
    @Autowired private EscaneoController escaneoController;

    @Test
    void fichaSinCodigo_recibeElGenerado_yElEscaneoLaEncuentra() {
        var corcho = corchoService.create(corcho(null));

        var etiquetas = escaneoController.etiquetas(new EtiquetasCodigoRequest(TipoCodigo.CORCHO, List.of(corcho.id())));

        var codigo = "COR-%06d".formatted(corcho.id());
        assertThat(etiquetas).singleElement().satisfies(e -> {
            assertThat(e.tipo()).isEqualTo("corcho");
            assertThat(e.codigo()).isEqualTo(codigo);
            assertThat(e.nombre()).isEqualTo("Corcho natural");
        });
        assertThat(corchoService.findById(corcho.id()).codigoBarras()).isEqualTo(codigo);
        assertThat(escaneoController.escanear(codigo).id()).isEqualTo(corcho.id());
    }

    @Test
    void fichaConCodigo_loConserva() {
        var corcho = corchoService.create(corcho("MIO-1"));

        var etiquetas = escaneoController.etiquetas(new EtiquetasCodigoRequest(TipoCodigo.CORCHO, List.of(corcho.id())));

        assertThat(etiquetas.getFirst().codigo()).isEqualTo("MIO-1");
    }

    @Test
    void codigoGeneradoYaEscritoEnOtraFicha_usaUnSufijo() {
        var corcho = corchoService.create(corcho(null));
        // Alguien escribió a mano en un lote el código que le tocaría al corcho.
        loteService.create(new LoteRequest("L-1", 2024, null, null, null, "COR-%06d".formatted(corcho.id())));

        var etiquetas = escaneoController.etiquetas(new EtiquetasCodigoRequest(TipoCodigo.CORCHO, List.of(corcho.id())));

        assertThat(etiquetas.getFirst().codigo()).isEqualTo("COR-%06d-2".formatted(corcho.id()));
    }

    @Test
    void barricaYLote_llevanSegundaLinea() {
        var barrica = barricaService.create(new BarricaRequest("B-7", new BigDecimal("225.000"), BigDecimal.ZERO,
                null, null, null, null, null, null, null));
        var lote = loteService.create(new LoteRequest("L-2024", 2024, null, null, null, null));

        var b = escaneoController.etiquetas(new EtiquetasCodigoRequest(TipoCodigo.BARRICA, List.of(barrica.id())));
        var l = escaneoController.etiquetas(new EtiquetasCodigoRequest(TipoCodigo.LOTE, List.of(lote.id())));

        assertThat(b.getFirst().codigo()).isEqualTo("BAR-%06d".formatted(barrica.id()));
        assertThat(b.getFirst().detalle()).isEqualTo("225 L");
        assertThat(l.getFirst().nombre()).isEqualTo("L-2024");
        assertThat(l.getFirst().detalle()).isEqualTo("Cosecha 2024");
    }

    @Test
    void fichaInexistente_da404() {
        assertThatThrownBy(() -> escaneoController.etiquetas(new EtiquetasCodigoRequest(TipoCodigo.VINO, List.of(999_999L))))
                .isInstanceOf(EntityNotFoundException.class);
    }

    private static CorchoRequest corcho(String codigo) {
        return new CorchoRequest("Corcho natural", 10, null, null, codigo);
    }
}
