package com.molinero.bodega.trazabilidad;

import com.molinero.bodega.analisis.AnalisisRequest;
import com.molinero.bodega.analisis.AnalisisService;
import com.molinero.bodega.analisis.OrigenAnalisis;
import com.molinero.bodega.analisis.ParametroAnalisis;
import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.TipoRecipiente;
import com.molinero.bodega.botella.BotellaRequest;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.lote.LoteRequest;
import com.molinero.bodega.lote.LoteService;
import com.molinero.bodega.operacion.CoupageRequest;
import com.molinero.bodega.operacion.DestinoTrasiego;
import com.molinero.bodega.operacion.OperacionService;
import com.molinero.bodega.operacion.TratamientoRequest;
import com.molinero.bodega.operacion.VinoCoupage;
import com.molinero.bodega.producto_enologico.ProductoEnologicoRequest;
import com.molinero.bodega.producto_enologico.ProductoEnologicoService;
import com.molinero.bodega.producto_enologico.UnidadProducto;
import com.molinero.bodega.vino.VinoRequest;
import com.molinero.bodega.vino.VinoService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class TrazabilidadIntegrationTest {

    @Autowired private TrazabilidadService trazabilidad;
    @Autowired private BarricaService barricaService;
    @Autowired private VinoService vinoService;
    @Autowired private LoteService loteService;
    @Autowired private BotellaService botellaService;
    @Autowired private OperacionService operacionService;
    @Autowired private AnalisisService analisisService;
    @Autowired private ProductoEnologicoService productoService;

    @Test
    void desdeUnaBotellaDeCoupageSeLlegaALosTratamientosDeLosVinosQueLoForman() {
        var lote = loteService.create(new LoteRequest("L-TRZ", 2025, "Pago del Molino", "Tempranillo", null, null)).id();
        var tempranillo = vino("Tempranillo TRZ", lote);
        var garnacha = vino("Garnacha TRZ", null);
        var b1 = recipiente("TRZ-1", TipoRecipiente.BARRICA);
        var b2 = recipiente("TRZ-2", TipoRecipiente.BARRICA);
        var deposito = recipiente("TRZ-D", TipoRecipiente.DEPOSITO);
        barricaService.llenar(b1, new BigDecimal("200"), tempranillo, "Prueba");
        barricaService.llenar(b2, new BigDecimal("100"), garnacha, "Prueba");

        var sulfuroso = productoService.create(new ProductoEnologicoRequest("Sulfuroso TRZ", new BigDecimal("1000"), null,
                null, null, null, UnidadProducto.GRAMO)).id();
        operacionService.tratar(new TratamientoRequest(List.of(b1), sulfuroso, new BigDecimal("5"), null));
        analisisService.crear(new AnalisisRequest(b1, LocalDate.now(), OrigenAnalisis.INTERNO, null, null, null,
                Map.of(ParametroAnalisis.PH, new BigDecimal("3.6"))));

        var coupage = operacionService.coupage(new CoupageRequest(new VinoCoupage(null, "Coupage TRZ", null, null, null),
                List.of(new DestinoTrasiego(b1, new BigDecimal("150")), new DestinoTrasiego(b2, new BigDecimal("50"))),
                List.of(new DestinoTrasiego(deposito, new BigDecimal("200"))), null));
        var botella = botellaService.create(new BotellaRequest(LocalDateTime.now().plusSeconds(1), null, 12,
                coupage.vinoId(), null, null, null, null, null, null, null, null, deposito)).id();

        var ficha = trazabilidad.deBotella(botella);

        assertThat(ficha.vino()).isEqualTo("Coupage TRZ");
        assertThat(ficha.barrica()).isEqualTo("TRZ-D");
        assertThat(ficha.lote()).isNull(); // el coupage no tiene lote; los suyos salen en la composición
        assertThat(ficha.composicion()).extracting(ComponenteTraza::vino, ComponenteTraza::porcentaje)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("Tempranillo TRZ", new BigDecimal("75.0")),
                        org.assertj.core.groups.Tuple.tuple("Garnacha TRZ", new BigDecimal("25.0")));
        assertThat(ficha.eventos()).filteredOn(e -> e.tipo() == TipoEvento.TRATAMIENTO).singleElement()
                .satisfies(e -> {
                    assertThat(e.vino()).isEqualTo("Tempranillo TRZ");
                    assertThat(e.barrica()).isEqualTo("TRZ-1");
                    assertThat(e.descripcion()).contains("Sulfuroso TRZ", "10 g", "5 g/hL");
                });
        assertThat(ficha.eventos()).extracting(EventoTraza::tipo)
                .contains(TipoEvento.ANALISIS, TipoEvento.COUPAGE, TipoEvento.EMBOTELLADO);
        assertThat(ficha.eventos().getFirst().tipo()).isEqualTo(TipoEvento.EMBOTELLADO);
        assertThat(ficha.recipientes()).contains("TRZ-1", "TRZ-D");

        // El lote del vino base se ve desde su propia ficha de vino.
        assertThat(vinoService.findById(tempranillo).loteId()).isEqualTo(lote);
    }

    @Test
    void elHistorialDeUnRecipienteJuntaMovimientosOperacionesYAnalisisSinRepetirlos() {
        var vino = vino("Historial TRZ", null);
        var origen = recipiente("TRZ-O", TipoRecipiente.BARRICA);
        var destino = recipiente("TRZ-X", TipoRecipiente.BARRICA);
        barricaService.llenar(origen, new BigDecimal("200"), vino, "Tarea #99");
        operacionService.trasegar(new com.molinero.bodega.operacion.TrasiegoRequest(origen,
                List.of(new DestinoTrasiego(destino, new BigDecimal("190"))), new BigDecimal("10"), null), null);
        analisisService.crear(new AnalisisRequest(destino, LocalDate.now(), OrigenAnalisis.INTERNO, "Enolab", null, null,
                Map.of(ParametroAnalisis.ACIDEZ_VOLATIL, new BigDecimal("1.2"))));

        var deOrigen = trazabilidad.deBarrica(origen);
        assertThat(deOrigen).extracting(EventoTraza::tipo).containsExactly(TipoEvento.TRASIEGO, TipoEvento.LLENADO);
        assertThat(deOrigen.getFirst().descripcion()).isEqualTo("Trasiego de 190 L a TRZ-X (190 L) · merma 10 L");

        var deDestino = trazabilidad.deBarrica(destino);
        // El análisis solo tiene fecha: cuenta desde el principio del día, antes del trasiego de hoy.
        assertThat(deDestino).extracting(EventoTraza::tipo).containsExactly(TipoEvento.TRASIEGO, TipoEvento.ANALISIS);
        assertThat(deDestino.getFirst().descripcion()).isEqualTo("Recibe 190 L de TRZ-O (trasiego)");
        assertThat(deDestino.get(1).alerta()).isTrue();
        assertThat(deDestino.get(1).descripcion()).startsWith("Enolab: Acidez volátil 1.2").contains("fuera de rango");

        assertThat(trazabilidad.deVino(vino)).extracting(EventoTraza::tipo)
                .contains(TipoEvento.TRASIEGO, TipoEvento.ANALISIS);
        assertThatThrownBy(() -> trazabilidad.deBarrica(-1L)).isInstanceOf(EntityNotFoundException.class);
    }

    private Long vino(String nombre, Long lote) {
        return vinoService.create(new VinoRequest(nombre, null, BigDecimal.TEN, null, null, lote, null)).id();
    }

    private Long recipiente(String nombre, TipoRecipiente tipo) {
        return barricaService.create(new BarricaRequest(nombre, new BigDecimal("1000"), BigDecimal.ZERO, null, null, null,
                null, null, null, null, tipo)).id();
    }
}
