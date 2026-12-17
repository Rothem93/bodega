package com.molinero.bodega.operacion;

import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.TipoRecipiente;
import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.MovimientoResponse;
import com.molinero.bodega.movimiento.MovimientoService;
import com.molinero.bodega.movimiento.TipoStock;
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
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "bodega.scheduler.intervalo-ms=3600000")
@Transactional
class TrasiegoIntegrationTest {

    @Autowired private OperacionService operacionService;
    @Autowired private BarricaService barricaService;
    @Autowired private VinoService vinoService;
    @Autowired private MovimientoService movimientoService;
    @Autowired private TareaService tareaService;

    @Test
    void trasiegoAVariosDestinosConMerma_vaciaElOrigenYCuadraLosMovimientos() {
        var vino = vino("Crianza");
        var a = recipiente("A", "225", TipoRecipiente.BARRICA);
        var b = recipiente("B", "225", TipoRecipiente.BARRICA);
        var c = recipiente("C", "1000", TipoRecipiente.DEPOSITO);
        barricaService.llenar(a, new BigDecimal("225"), vino, "Prueba");

        var operacion = operacionService.trasegar(new TrasiegoRequest(a,
                List.of(new DestinoTrasiego(b, new BigDecimal("150")), new DestinoTrasiego(c, new BigDecimal("72"))),
                new BigDecimal("3"), "Primer trasiego"), null);

        var origen = barricaService.findById(a);
        assertThat(origen.cantidad()).isZero();
        assertThat(origen.vinoId()).isNull();
        assertThat(barricaService.findById(b).cantidad()).isEqualByComparingTo("150");
        assertThat(barricaService.findById(b).vinoId()).isEqualTo(vino);
        assertThat(barricaService.findById(c).cantidad()).isEqualByComparingTo("72");
        assertThat(operacion.litros()).isEqualByComparingTo("222");
        assertThat(operacion.mermaLitros()).isEqualByComparingTo("3");
        assertThat(operacion.vinoId()).isEqualTo(vino);

        for (var id : List.of(a, b, c)) {
            assertThat(sumaMovimientos(id)).isEqualByComparingTo(barricaService.findById(id).cantidad());
        }
        var deA = movimientos(a);
        assertThat(deA).extracting(MovimientoResponse::motivo)
                .contains(MotivoMovimiento.TRASIEGO, MotivoMovimiento.MERMA);
        assertThat(deA).filteredOn(m -> m.motivo() == MotivoMovimiento.TRASIEGO)
                .allSatisfy(m -> assertThat(m.referencia()).isEqualTo("Operación #" + operacion.id()));
        assertThat(operacionService.buscar(c, PageRequest.of(0, 10)).getContent())
                .extracting(OperacionResponse::id).containsExactly(operacion.id());
    }

    @Test
    void trasiegoParcial_dejaElRestoEnElOrigen() {
        var vino = vino("Joven");
        var a = recipiente("A2", "500", TipoRecipiente.DEPOSITO);
        var b = recipiente("B2", "225", TipoRecipiente.BARRICA);
        barricaService.llenar(a, new BigDecimal("400"), vino, "Prueba");

        operacionService.trasegar(new TrasiegoRequest(a, List.of(new DestinoTrasiego(b, new BigDecimal("225"))), null, null), null);

        assertThat(barricaService.findById(a).cantidad()).isEqualByComparingTo("175");
        assertThat(barricaService.findById(a).vinoId()).isEqualTo(vino);
    }

    @Test
    void rechazos_sinVino_masDeLoQueHay_mismoDestinoDosVeces_origenComoDestino() {
        var vino = vino("Rosado");
        var vacia = recipiente("V", "225", TipoRecipiente.BARRICA);
        var a = recipiente("A3", "225", TipoRecipiente.BARRICA);
        var b = recipiente("B3", "225", TipoRecipiente.BARRICA);
        barricaService.llenar(a, new BigDecimal("100"), vino, "Prueba");

        assertThatThrownBy(() -> trasegar(vacia, b, "10")).hasMessageContaining("no tiene vino");
        assertThatThrownBy(() -> trasegar(a, b, "101")).hasMessageContaining("tiene 100 L y se quieren sacar 101 L");
        assertThatThrownBy(() -> trasegar(a, a, "10")).hasMessageContaining("no puede ser también destino");
        assertThatThrownBy(() -> operacionService.trasegar(new TrasiegoRequest(a, List.of(
                new DestinoTrasiego(b, BigDecimal.ONE), new DestinoTrasiego(b, BigDecimal.ONE)), null, null), null))
                .hasMessageContaining("aparece dos veces");
    }

    @Test
    void tareaDeTrasiego_sinLitros_pasaTodoYApuntaLaTarea() {
        var vino = vino("Reserva");
        var a = recipiente("A4", "225", TipoRecipiente.BARRICA);
        var b = recipiente("B4", "225", TipoRecipiente.BARRICA);
        barricaService.llenar(a, new BigDecimal("200"), vino, "Prueba");

        var tarea = tareaService.crear(new TareaRequest(TipoTarea.TRASIEGO, LocalDateTime.now(), a, null, null, null,
                null, null, null, null, null, "Trasiego programado", b));
        var ejecutada = tareaService.ejecutar(tarea.id());

        assertThat(ejecutada.estado()).isEqualTo(EstadoTarea.COMPLETADA);
        assertThat(barricaService.findById(b).cantidad()).isEqualByComparingTo("200");
        assertThat(barricaService.findById(a).vinoId()).isNull();
        assertThat(operacionService.buscar(b, PageRequest.of(0, 10)).getContent())
                .singleElement().satisfies(o -> assertThat(o.tareaId()).isEqualTo(tarea.id()));
    }

    @Test
    void tareaDeTrasiegoPendiente_impideBorrarElDestino() {
        var a = recipiente("A5", "225", TipoRecipiente.BARRICA);
        var b = recipiente("B5", "225", TipoRecipiente.BARRICA);
        tareaService.crear(new TareaRequest(TipoTarea.TRASIEGO, LocalDateTime.now().plusDays(1), a, null, null, null,
                null, null, null, null, null, null, b));

        assertThatThrownBy(() -> barricaService.delete(b)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void relleno_completaRecipientesDelMismoVinoConMotivoRelleno() {
        var vino = vino("Relleno");
        var reserva = recipiente("Reserva R", "100", TipoRecipiente.BARRICA);
        var b1 = recipiente("R1", "225", TipoRecipiente.BARRICA);
        var b2 = recipiente("R2", "225", TipoRecipiente.BARRICA);
        barricaService.llenar(reserva, new BigDecimal("60"), vino, "Prueba");
        barricaService.llenar(b1, new BigDecimal("220"), vino, "Prueba");
        barricaService.llenar(b2, new BigDecimal("218.5"), vino, "Prueba");

        var operacion = operacionService.rellenar(new RellenoRequest(reserva, List.of(
                new DestinoTrasiego(b1, new BigDecimal("5")), new DestinoTrasiego(b2, new BigDecimal("6.5"))), "Ronda"));

        assertThat(operacion.tipo()).isEqualTo(TipoOperacion.RELLENO);
        assertThat(barricaService.findById(reserva).cantidad()).isEqualByComparingTo("48.5");
        assertThat(barricaService.findById(b1).cantidad()).isEqualByComparingTo("225");
        assertThat(barricaService.findById(b2).cantidad()).isEqualByComparingTo("225");
        assertThat(movimientos(b1)).extracting(MovimientoResponse::motivo).contains(MotivoMovimiento.RELLENO);
    }

    @Test
    void relleno_aUnRecipienteVacioOConOtroVino_seRechaza() {
        var tinto = vino("Tinto R");
        var blanco = vino("Blanco R");
        var reserva = recipiente("Reserva R2", "100", TipoRecipiente.BARRICA);
        var vacia = recipiente("Vacía R2", "225", TipoRecipiente.BARRICA);
        var otra = recipiente("Otra R2", "225", TipoRecipiente.BARRICA);
        barricaService.llenar(reserva, new BigDecimal("50"), tinto, "Prueba");
        barricaService.llenar(otra, new BigDecimal("100"), blanco, "Prueba");

        assertThatThrownBy(() -> operacionService.rellenar(new RellenoRequest(reserva,
                List.of(new DestinoTrasiego(vacia, BigDecimal.ONE)), null)))
                .hasMessageContaining("'Vacía R2' está vacío o tiene otro");
        assertThatThrownBy(() -> operacionService.rellenar(new RellenoRequest(reserva,
                List.of(new DestinoTrasiego(otra, BigDecimal.ONE)), null)))
                .hasMessageContaining("usa un trasiego");
    }

    @Test
    void merma_descuentaYSeFiltraPorMotivo_yAlLlegarACeroQuitaElVino() {
        var vino = vino("Merma");
        var barrica = recipiente("M1", "225", TipoRecipiente.BARRICA);
        barricaService.llenar(barrica, new BigDecimal("10"), vino, "Prueba");

        var operacion = operacionService.registrarMerma(new MermaRequest(barrica, new BigDecimal("2.5"), "Evaporación"));

        assertThat(operacion.tipo()).isEqualTo(TipoOperacion.MERMA);
        assertThat(operacion.mermaLitros()).isEqualByComparingTo("2.5");
        assertThat(barricaService.findById(barrica).cantidad()).isEqualByComparingTo("7.5");
        assertThat(movimientoService.buscar(TipoStock.BARRICA, barrica, MotivoMovimiento.MERMA, null, null,
                PageRequest.of(0, 10)).getContent()).singleElement()
                .satisfies(m -> assertThat(m.cantidad()).isEqualByComparingTo("-2.5"));

        assertThatThrownBy(() -> operacionService.registrarMerma(new MermaRequest(barrica, new BigDecimal("8"), null)))
                .hasMessageContaining("tiene 7.5 L y se quieren dar por perdidos 8 L");
        operacionService.registrarMerma(new MermaRequest(barrica, new BigDecimal("7.5"), null));
        assertThat(barricaService.findById(barrica).vinoId()).isNull();
        assertThat(operacionService.buscar(barrica, PageRequest.of(0, 10)).getContent()).hasSize(2);
    }

    private void trasegar(Long origen, Long destino, String litros) {
        operacionService.trasegar(new TrasiegoRequest(origen, List.of(new DestinoTrasiego(destino, new BigDecimal(litros))),
                null, null), null);
    }

    private List<MovimientoResponse> movimientos(Long barricaId) {
        return movimientoService.buscar(TipoStock.BARRICA, barricaId, null, null, null, PageRequest.of(0, 100)).getContent();
    }

    private BigDecimal sumaMovimientos(Long barricaId) {
        return movimientos(barricaId).stream().map(MovimientoResponse::cantidad).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Long vino(String nombre) {
        return vinoService.create(new VinoRequest(nombre, null, BigDecimal.TEN, null, null, null, null)).id();
    }

    private Long recipiente(String nombre, String capacidad, TipoRecipiente tipo) {
        return barricaService.create(new BarricaRequest(nombre, new BigDecimal(capacidad), BigDecimal.ZERO, null, null,
                null, null, null, null, null, tipo)).id();
    }
}
