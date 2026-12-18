package com.molinero.bodega.barrica;

import com.molinero.bodega.panel.CrianzaCumplida;
import com.molinero.bodega.panel.PanelService;
import com.molinero.bodega.vino.VinoRequest;
import com.molinero.bodega.vino.VinoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CrianzaIntegrationTest {

    @Autowired private BarricaService barricaService;
    @Autowired private VinoService vinoService;
    @Autowired private PanelService panelService;

    @Test
    void cadaLlenadoTrasVaciarSumaUnUso_yCompletarNoReiniciaLaCrianza() {
        var vino = vino("Uso", null);
        var id = barrica("U-1");

        barricaService.llenar(id, new BigDecimal("200"), vino, "Prueba");
        var llenado = barricaService.findById(id).fechaLlenado();
        barricaService.llenar(id, new BigDecimal("225"), vino, "Completar");
        assertThat(barricaService.findById(id).usos()).isEqualTo(1);
        assertThat(barricaService.findById(id).fechaLlenado()).isEqualTo(llenado);

        barricaService.vaciar(id, "Prueba");
        barricaService.llenar(id, new BigDecimal("225"), vino, "Prueba");
        assertThat(barricaService.findById(id).usos()).isEqualTo(2);
    }

    @Test
    void elPanelAvisaCuandoElVinoCumpleSusMesesDeCrianza() {
        var vino = vino("Crianza P", 6);
        var cumplida = barrica("C-1");
        var joven = barrica("C-2");
        barricaService.llenar(cumplida, new BigDecimal("225"), vino, "Prueba");
        barricaService.llenar(joven, new BigDecimal("225"), vino, "Prueba");
        // Llenada hace 7 meses (la ficha permite corregir la fecha de llenado), con ubicación en la nave.
        var ficha = barricaService.findById(cumplida);
        barricaService.update(cumplida, new BarricaRequest(ficha.nombre(), ficha.capacidad(), ficha.cantidad(),
                LocalDateTime.now().minusMonths(7), null, null, null, null, vino, ficha.codigoBarras(),
                TipoRecipiente.BARRICA, Tostado.MEDIO_PLUS, 2023, null, "Nave 1", "B", "2"));

        var avisos = panelService.alertas().crianzaCumplida();

        assertThat(avisos).extracting(CrianzaCumplida::barricaId).contains(cumplida).doesNotContain(joven);
        var actualizada = barricaService.findById(cumplida);
        assertThat(actualizada.tostado()).isEqualTo(Tostado.MEDIO_PLUS);
        assertThat(actualizada.zona()).isEqualTo("Nave 1");
        assertThat(actualizada.usos()).isEqualTo(1); // sin usos en la petición, se conservan
    }

    private Long vino(String nombre, Integer meses) {
        return vinoService.create(new VinoRequest(nombre, null, BigDecimal.TEN, null, null, null, null, meses)).id();
    }

    private Long barrica(String nombre) {
        return barricaService.create(new BarricaRequest(nombre, new BigDecimal("225"), BigDecimal.ZERO, null, null, null,
                null, null, null, null, TipoRecipiente.BARRICA)).id();
    }
}
