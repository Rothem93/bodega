package com.molinero.bodega.operacion;

import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.TipoRecipiente;
import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.MovimientoResponse;
import com.molinero.bodega.movimiento.MovimientoService;
import com.molinero.bodega.movimiento.TipoStock;
import com.molinero.bodega.vino.ComponenteVino;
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

@SpringBootTest
@Transactional
class CoupageIntegrationTest {

    @Autowired private OperacionService operacionService;
    @Autowired private BarricaService barricaService;
    @Autowired private VinoService vinoService;
    @Autowired private MovimientoService movimientoService;

    @Test
    void coupage60_40_creaElVinoConSuComposicionYCosteMedio() {
        var tempranillo = vino("Tempranillo C", "10");
        var garnacha = vino("Garnacha C", "5");
        var a = recipiente("Coupage A", "225");
        var b = recipiente("Coupage B", "225");
        var destino = recipiente("Coupage destino", "225");
        barricaService.llenar(a, new BigDecimal("200"), tempranillo, "Prueba");
        barricaService.llenar(b, new BigDecimal("100"), garnacha, "Prueba");

        var operacion = operacionService.coupage(new CoupageRequest(
                new VinoCoupage(null, "Mezcla 60/40", null, null, null),
                List.of(linea(a, "120"), linea(b, "80")), List.of(linea(destino, "200")), "Prueba"));

        assertThat(operacion.tipo()).isEqualTo(TipoOperacion.COUPAGE);
        assertThat(operacion.origenes()).extracting(DestinoTrasiego::barricaId).containsExactly(a, b);
        var mezcla = vinoService.findById(operacion.vinoId());
        assertThat(mezcla.nombre()).isEqualTo("Mezcla 60/40");
        assertThat(mezcla.coste()).isEqualByComparingTo("8.00"); // (10·120 + 5·80) / 200
        var composicion = vinoService.composicion(mezcla.id());
        assertThat(composicion).extracting(ComponenteVino::vinoId).containsExactly(tempranillo, garnacha);
        assertThat(composicion.get(0).litros()).isEqualByComparingTo("120");
        assertThat(composicion.get(1).litros()).isEqualByComparingTo("80");

        assertThat(barricaService.findById(a).cantidad()).isEqualByComparingTo("80");
        assertThat(barricaService.findById(b).cantidad()).isEqualByComparingTo("20");
        var lleno = barricaService.findById(destino);
        assertThat(lleno.vinoId()).isEqualTo(mezcla.id());
        assertThat(lleno.cantidad()).isEqualByComparingTo("200");
        assertThat(movimientos(destino)).extracting(MovimientoResponse::motivo).containsExactly(MotivoMovimiento.COUPAGE);
        assertThat(operacionService.buscar(a, PageRequest.of(0, 10)).getContent()).extracting(OperacionResponse::id)
                .contains(operacion.id());

        // Un vino que forma parte de un coupage no se borra.
        assertThatThrownBy(() -> vinoService.delete(garnacha)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void coupageAUnVinoExistente_sumaComposicionYVaciaElOrigenQueSeAcaba() {
        var tinto = vino("Tinto CE", "6");
        var blanco = vino("Blanco CE", "4");
        var mezcla = vino("Mezcla CE", "5");
        var a = recipiente("CE A", "225");
        var b = recipiente("CE B", "225");
        var destino = recipiente("CE destino", "500");
        barricaService.llenar(a, new BigDecimal("50"), tinto, "Prueba");
        barricaService.llenar(b, new BigDecimal("50"), blanco, "Prueba");
        barricaService.llenar(destino, new BigDecimal("10"), mezcla, "Prueba");

        operacionService.coupage(new CoupageRequest(new VinoCoupage(mezcla, null, null, null, null),
                List.of(linea(a, "50"), linea(b, "30")), List.of(linea(destino, "80")), null));

        assertThat(barricaService.findById(a).vinoId()).isNull();
        assertThat(barricaService.findById(destino).cantidad()).isEqualByComparingTo("90");
        assertThat(vinoService.findById(mezcla).coste()).isEqualByComparingTo("5"); // un vino existente no cambia
        assertThat(vinoService.composicion(mezcla)).extracting(ComponenteVino::vinoId).containsExactly(tinto, blanco);
    }

    @Test
    void coupage_rechazaUnSoloVinoSumasDistintasYDestinoConOtroVino() {
        var tinto = vino("Tinto CR", "6");
        var blanco = vino("Blanco CR", "4");
        var otro = vino("Otro CR", "4");
        var a = recipiente("CR A", "225");
        var a2 = recipiente("CR A2", "225");
        var b = recipiente("CR B", "225");
        var ocupado = recipiente("CR ocupado", "225");
        var vacio = recipiente("CR vacío", "225");
        barricaService.llenar(a, new BigDecimal("50"), tinto, "Prueba");
        barricaService.llenar(a2, new BigDecimal("50"), tinto, "Prueba");
        barricaService.llenar(b, new BigDecimal("50"), blanco, "Prueba");
        barricaService.llenar(ocupado, new BigDecimal("10"), otro, "Prueba");
        var nuevo = new VinoCoupage(null, "Mezcla CR", null, null, null);

        assertThatThrownBy(() -> operacionService.coupage(new CoupageRequest(nuevo,
                List.of(linea(a, "10"), linea(a2, "10")), List.of(linea(vacio, "20")), null)))
                .hasMessageContaining("al menos dos vinos distintos");
        assertThatThrownBy(() -> operacionService.coupage(new CoupageRequest(nuevo,
                List.of(linea(a, "10"), linea(b, "10")), List.of(linea(vacio, "19")), null)))
                .hasMessageContaining("deben coincidir");
        assertThatThrownBy(() -> operacionService.coupage(new CoupageRequest(nuevo,
                List.of(linea(a, "10"), linea(b, "10")), List.of(linea(ocupado, "20")), null)))
                .hasMessageContaining("otro vino");
        assertThatThrownBy(() -> operacionService.coupage(new CoupageRequest(new VinoCoupage(tinto, "Y", null, null, null),
                List.of(linea(a, "10"), linea(b, "10")), List.of(linea(vacio, "20")), null)))
                .hasMessageContaining("no ambos");
    }

    private static DestinoTrasiego linea(Long barricaId, String litros) {
        return new DestinoTrasiego(barricaId, new BigDecimal(litros));
    }

    private List<MovimientoResponse> movimientos(Long barricaId) {
        return movimientoService.buscar(TipoStock.BARRICA, barricaId, MotivoMovimiento.COUPAGE, null, null,
                PageRequest.of(0, 100)).getContent();
    }

    private Long vino(String nombre, String coste) {
        return vinoService.create(new VinoRequest(nombre, null, new BigDecimal(coste), null, null, null, null)).id();
    }

    private Long recipiente(String nombre, String capacidad) {
        return barricaService.create(new BarricaRequest(nombre, new BigDecimal(capacidad), BigDecimal.ZERO, null, null,
                null, null, null, null, null, TipoRecipiente.BARRICA)).id();
    }
}
