package com.molinero.bodega.analisis;

import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.TipoRecipiente;
import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.panel.PanelService;
import com.molinero.bodega.tarea.EstadoTarea;
import com.molinero.bodega.tarea.TareaRequest;
import com.molinero.bodega.tarea.TareaService;
import com.molinero.bodega.tarea.TipoTarea;
import com.molinero.bodega.vino.VinoRequest;
import com.molinero.bodega.vino.VinoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class AnalisisIntegrationTest {

    @Autowired private AnalisisService analisisService;
    @Autowired private BarricaService barricaService;
    @Autowired private VinoService vinoService;
    @Autowired private TareaService tareaService;
    @Autowired private PanelService panelService;
    @Autowired private CatalogoService catalogoService;

    @Test
    void registrarDesdeUnaTareaDeControles_laCompletaYCopiaElVino() {
        var barrica = barricaLlena("AT", null);
        var tarea = tareaService.crear(new TareaRequest(TipoTarea.QUIMICOS_CONTROLES, LocalDateTime.now().minusHours(1),
                barrica, null, null, null, null, null, null, null, null, "Control mensual")).id();
        // El planificador ya no la ejecuta: espera al resultado.
        assertThat(tareaService.findPendientesParaEjecutar()).noneMatch(t -> t.id().equals(tarea));

        var analisis = analisisService.crear(request(barrica, tarea, Map.of(ParametroAnalisis.PH, "3.5")));

        assertThat(analisis.vinoId()).isEqualTo(barricaService.findById(barrica).vinoId());
        assertThat(analisis.tareaId()).isEqualTo(tarea);
        assertThat(analisis.usuario()).isNotBlank();
        assertThat(tareaService.findById(tarea).estado()).isEqualTo(EstadoTarea.COMPLETADA);
        // Una tarea ya completada no se completa otra vez.
        assertThatThrownBy(() -> analisisService.crear(request(barrica, tarea, Map.of(ParametroAnalisis.PH, "3.5"))))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("pendientes");
    }

    @Test
    void tareaDeOtroTipoOOtroRecipienteYRecipienteVacio_dan409() {
        var barrica = barricaLlena("AX", null);
        var otra = barricaLlena("AY", null);
        var vaciado = tareaService.crear(new TareaRequest(TipoTarea.VACIADO, LocalDateTime.now().plusDays(1),
                barrica, null, null, null, null, null, null, null, null, null)).id();
        var controlDeOtra = tareaService.crear(new TareaRequest(TipoTarea.QUIMICOS_CONTROLES, LocalDateTime.now(),
                otra, null, null, null, null, null, null, null, null, null)).id();
        var vacia = barricaService.create(new BarricaRequest("AV", new BigDecimal("225"), BigDecimal.ZERO, null, null,
                null, null, null, null, null, TipoRecipiente.BARRICA)).id();

        assertThatThrownBy(() -> analisisService.crear(request(barrica, vaciado, Map.of(ParametroAnalisis.PH, "3.5"))))
                .hasMessageContaining("no es de químicos");
        assertThatThrownBy(() -> analisisService.crear(request(barrica, controlDeOtra, Map.of(ParametroAnalisis.PH, "3.5"))))
                .hasMessageContaining("otro recipiente");
        assertThatThrownBy(() -> analisisService.crear(request(vacia, null, Map.of(ParametroAnalisis.PH, "3.5"))))
                .hasMessageContaining("no tiene vino");
    }

    @Test
    void volatilFueraDeRango_saleEnElPanelYUnAnalisisNuevoLaQuita() {
        var barrica = barricaLlena("AP", null);

        var malo = analisisService.crear(request(barrica, null, Map.of(ParametroAnalisis.ACIDEZ_VOLATIL, "0.9",
                ParametroAnalisis.PH, "3.5")));
        assertThat(malo.fueraDeRango()).singleElement().satisfies(f -> {
            assertThat(f.parametro()).isEqualTo(ParametroAnalisis.ACIDEZ_VOLATIL);
            assertThat(f.maximo()).isEqualByComparingTo("0.8");
        });
        assertThat(panelService.alertas().analisisFueraDeRango()).extracting(AnalisisResponse::id).contains(malo.id());

        analisisService.crear(request(barrica, null, Map.of(ParametroAnalisis.ACIDEZ_VOLATIL, "0.6")));
        assertThat(panelService.alertas().analisisFueraDeRango()).extracting(AnalisisResponse::barricaId)
                .doesNotContain(barrica);
        // Y el histórico del recipiente muestra la evolución, el más reciente primero.
        assertThat(analisisService.buscar(barrica, null, null, null, PageRequest.of(0, 10)).getContent())
                .extracting(a -> a.valores().get(ParametroAnalisis.ACIDEZ_VOLATIL))
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("0.6"), new BigDecimal("0.9"));
    }

    @Test
    void elRangoDelTipoDeVinoSustituyeAlGeneral() {
        var tinto = catalogoService.create(TipoCatalogo.VINO, "Tinto análisis").id();
        var barrica = barricaLlena("AR", tinto);
        // General: SO₂ total hasta 150. Para tintos, hasta 100.
        analisisService.crearRango(new RangoAnalisisRequest(tinto, ParametroAnalisis.SO2_TOTAL, null, new BigDecimal("100")));

        var analisis = analisisService.crear(request(barrica, null, Map.of(ParametroAnalisis.SO2_TOTAL, "120")));

        assertThat(analisis.fueraDeRango()).extracting(FueraDeRango::parametro).containsExactly(ParametroAnalisis.SO2_TOTAL);
        assertThatThrownBy(() -> analisisService.crearRango(
                new RangoAnalisisRequest(tinto, ParametroAnalisis.SO2_TOTAL, null, BigDecimal.ONE)))
                .hasMessageContaining("Ya hay un rango");
        // El tipo con rangos propios no se borra del catálogo.
        assertThatThrownBy(() -> catalogoService.delete(TipoCatalogo.VINO, tinto)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void vaciarElRecipiente_quitaSuAlertaDelPanel() {
        var barrica = barricaLlena("AQ", null);
        analisisService.crear(request(barrica, null, Map.of(ParametroAnalisis.PH, "4.2")));
        assertThat(panelService.alertas().analisisFueraDeRango()).extracting(AnalisisResponse::barricaId).contains(barrica);

        barricaService.vaciar(barrica, "Prueba");

        assertThat(panelService.alertas().analisisFueraDeRango()).extracting(AnalisisResponse::barricaId)
                .doesNotContain(barrica);
    }

    private AnalisisRequest request(Long barrica, Long tarea, Map<ParametroAnalisis, String> valores) {
        var decimales = new java.util.EnumMap<ParametroAnalisis, BigDecimal>(ParametroAnalisis.class);
        valores.forEach((p, v) -> decimales.put(p, new BigDecimal(v)));
        return new AnalisisRequest(barrica, LocalDate.now(), OrigenAnalisis.INTERNO, null, tarea, null, decimales);
    }

    private Long barricaLlena(String nombre, Long tipoVino) {
        var vino = vinoService.create(new VinoRequest("Vino " + nombre, null, BigDecimal.TEN, null, tipoVino, null, null)).id();
        var id = barricaService.create(new BarricaRequest(nombre, new BigDecimal("225"), BigDecimal.ZERO, null, null, null,
                null, null, null, null, TipoRecipiente.BARRICA)).id();
        barricaService.llenar(id, new BigDecimal("225"), vino, "Prueba");
        return id;
    }
}
