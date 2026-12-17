package com.molinero.bodega.operacion;

import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.vino.VinoRequest;
import com.molinero.bodega.vino.VinoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Un trasiego que falla a mitad no deja nada hecho. La clase no es {@code @Transactional} a propósito: con la
 * transacción del test, lo que cambió antes del fallo seguiría visible y no se podría comprobar el rollback.
 */
@SpringBootTest(properties = "bodega.scheduler.intervalo-ms=3600000")
class TrasiegoFallidoIntegrationTest {

    @Autowired private OperacionService operacionService;
    @Autowired private BarricaService barricaService;
    @Autowired private VinoService vinoService;

    @Test
    void segundoDestinoConOtroVino_noCambiaNada() {
        var tinto = vinoService.create(new VinoRequest("Tinto rollback", null, BigDecimal.TEN, null, null, null, null)).id();
        var blanco = vinoService.create(new VinoRequest("Blanco rollback", null, BigDecimal.TEN, null, null, null, null)).id();
        var origen = recipiente("Origen rollback");
        var libre = recipiente("Libre rollback");
        var ocupada = recipiente("Ocupada rollback");
        barricaService.llenar(origen, new BigDecimal("200"), tinto, "Prueba");
        barricaService.llenar(ocupada, new BigDecimal("50"), blanco, "Prueba");

        assertThatThrownBy(() -> operacionService.trasegar(new TrasiegoRequest(origen, List.of(
                        new DestinoTrasiego(libre, new BigDecimal("100")),
                        new DestinoTrasiego(ocupada, new BigDecimal("50"))), null, null), null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("contiene otro vino");

        assertThat(barricaService.findById(origen).cantidad()).isEqualByComparingTo("200");
        assertThat(barricaService.findById(libre).cantidad()).isZero();
        assertThat(barricaService.findById(libre).vinoId()).isNull();
        assertThat(barricaService.findById(ocupada).cantidad()).isEqualByComparingTo("50");
        assertThat(operacionService.buscar(origen, PageRequest.of(0, 10)).getContent()).isEmpty();
    }

    private Long recipiente(String nombre) {
        return barricaService.create(new BarricaRequest(nombre, new BigDecimal("225"), BigDecimal.ZERO, null, null,
                null, null, null, null, null)).id();
    }
}
