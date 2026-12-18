package com.molinero.bodega.accion;

import com.molinero.bodega.accion.EmbotellarService;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.domain.Barrica;
import com.molinero.bodega.barrica.infrastructure.persistence.BarricaRepository;
import com.molinero.bodega.botella.BotellaResponse;
import com.molinero.bodega.canula.domain.Canula;
import com.molinero.bodega.canula.infrastructure.persistence.CanulaRepository;
import com.molinero.bodega.corcho.domain.Corcho;
import com.molinero.bodega.corcho.infrastructure.persistence.CorchoRepository;
import com.molinero.bodega.etiqueta.PosicionEtiqueta;
import com.molinero.bodega.etiqueta.domain.Etiqueta;
import com.molinero.bodega.etiqueta.infrastructure.persistence.EtiquetaRepository;
import com.molinero.bodega.vino.domain.Vino;
import com.molinero.bodega.vino.infrastructure.persistence.VinoRepository;
import com.molinero.bodega.escaneo.infrastructure.web.EscaneoController;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class EmbotellarIntegrationTest {

    @Autowired private EmbotellarService embotellarService;
    @Autowired private BarricaService barricaService;
    @Autowired private BarricaRepository barricaRepository;
    @Autowired private VinoRepository vinoRepository;
    @Autowired private CorchoRepository corchoRepository;
    @Autowired private CanulaRepository canulaRepository;
    @Autowired private EtiquetaRepository etiquetaRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private EscaneoController escaneoController;

    @Test
    void embotellar_unaBotellaDe375ml_guardaLosLitrosSinRedondear() {
        var barrica = new Barrica();
        barrica.setNombre("Barrica");
        barrica.setCapacidad(new BigDecimal("225.125"));
        barrica.setCantidad(new BigDecimal("100"));
        barrica.setUmbralWarning(new BigDecimal("10.375"));
        barrica = barricaRepository.save(barrica);

        var vino = new Vino();
        vino.setNombre("Albariño");
        vino.setCoste(new BigDecimal("100"));
        vino = vinoRepository.save(vino);
        barrica.setVinoId(vino.getId());

        var corcho = new Corcho();
        corcho.setNombre("Corcho");
        corcho.setCantidad(10);
        corcho = corchoRepository.save(corcho);

        var canula = new Canula();
        canula.setNombre("Cánula");
        canula.setCantidad(10);
        canula = canulaRepository.save(canula);

        var delantera = new Etiqueta();
        delantera.setNombre("Delantera");
        delantera.setCantidad(10);
        delantera.setPosicion(PosicionEtiqueta.DELANTERA);
        delantera = etiquetaRepository.save(delantera);

        var trasera = new Etiqueta();
        trasera.setNombre("Trasera");
        trasera.setCantidad(10);
        trasera.setPosicion(PosicionEtiqueta.TRASERA);
        trasera = etiquetaRepository.save(trasera);

        embotellarService.embotellar(new EmbotellarRequest(vino.getId(), barrica.getId(), 1, corcho.getId(), canula.getId(),
                delantera.getId(), trasera.getId(), new BigDecimal("0.375")));

        // Forzar la lectura desde la base de datos: en memoria el valor siempre es exacto.
        entityManager.flush();
        entityManager.clear();

        var guardada = barricaRepository.findById(barrica.getId()).orElseThrow();
        assertThat(guardada.getCantidad()).isEqualByComparingTo("99.625");
        assertThat(guardada.getCapacidad()).isEqualByComparingTo("225.125");
        assertThat(guardada.getUmbralWarning()).isEqualByComparingTo("10.375");
    }

    @Test
    void embotellar_flujoCompleto() {
        var barrica = new Barrica();
        barrica.setNombre("Barrica Roble Frances");
        barrica.setCapacidad(new BigDecimal("225"));
        barrica.setCantidad(new BigDecimal("100"));
        barrica.setTipoBarricaId(null);
        barrica = barricaRepository.save(barrica);

        var vino = new Vino();
        vino.setNombre("Malbec Reserva");
        vino.setCoste(new BigDecimal("500"));
        vino = vinoRepository.save(vino);
        barrica.setVinoId(vino.getId());

        var corcho = new Corcho();
        corcho.setNombre("Corcho Natural");
        corcho.setCantidad(200);
        corcho.setTipoCorchoId(null);
        corcho = corchoRepository.save(corcho);

        var canula = new Canula();
        canula.setNombre("Cánula Estándar");
        canula.setCantidad(200);
        canula.setTipoCanulaId(null);
        canula = canulaRepository.save(canula);

        var etiquetaDelantera = new Etiqueta();
        etiquetaDelantera.setNombre("Etiqueta Premium Delantera");
        etiquetaDelantera.setCantidad(200);
        etiquetaDelantera.setPosicion(PosicionEtiqueta.DELANTERA);
        etiquetaDelantera = etiquetaRepository.save(etiquetaDelantera);

        var etiquetaTrasera = new Etiqueta();
        etiquetaTrasera.setNombre("Etiqueta Premium Trasera");
        etiquetaTrasera.setCantidad(200);
        etiquetaTrasera.setPosicion(PosicionEtiqueta.TRASERA);
        etiquetaTrasera = etiquetaRepository.save(etiquetaTrasera);

        var request = new EmbotellarRequest(
                vino.getId(), barrica.getId(), 50, corcho.getId(), canula.getId(),
                etiquetaDelantera.getId(), etiquetaTrasera.getId(), null);

        BotellaResponse botella = embotellarService.embotellar(request);

        assertThat(botella.id()).isNotNull();
        assertThat(botella.cantidad()).isEqualTo(50);
        assertThat(botella.vinoId()).isEqualTo(vino.getId());
        assertThat(botella.barricaId()).isEqualTo(barrica.getId());
        // La botella sale con código propio y se puede escanear.
        assertThat(botella.codigoBarras()).startsWith("BOT-");
        assertThat(escaneoController.escanear(botella.codigoBarras()).tipo()).isEqualTo("botella");

        // Verificar que se decrementaron los stocks
        var barricaActualizada = barricaRepository.findById(barrica.getId()).orElseThrow();
        assertThat(barricaActualizada.getCantidad()).isEqualByComparingTo(new BigDecimal("62.50")); // 100 - 50*0.75

        var corchoActualizado = corchoRepository.findById(corcho.getId()).orElseThrow();
        assertThat(corchoActualizado.getCantidad()).isEqualTo(150); // 200 - 50

        var canulaActualizada = canulaRepository.findById(canula.getId()).orElseThrow();
        assertThat(canulaActualizada.getCantidad()).isEqualTo(150);

        var etiquetaDelanteraActualizada = etiquetaRepository.findById(etiquetaDelantera.getId()).orElseThrow();
        assertThat(etiquetaDelanteraActualizada.getCantidad()).isEqualTo(150);

        var etiquetaTraseraActualizada = etiquetaRepository.findById(etiquetaTrasera.getId()).orElseThrow();
        assertThat(etiquetaTraseraActualizada.getCantidad()).isEqualTo(150);
    }

    @Test
    void embotellar_stockInsuficiente_rollback() {
        var barrica = new Barrica();
        barrica.setNombre("Barrica Pequeña");
        barrica.setCapacidad(new BigDecimal("10"));
        barrica.setCantidad(new BigDecimal("5")); // Solo 5 litros
        barrica = barricaRepository.save(barrica);

        var vino = new Vino();
        vino.setNombre("Malbec");
        vino.setCoste(new BigDecimal("100"));
        vino = vinoRepository.save(vino);
        barrica.setVinoId(vino.getId());

        var corcho = new Corcho();
        corcho.setNombre("Corcho");
        corcho.setCantidad(200);
        corcho = corchoRepository.save(corcho);

        var canula = new Canula();
        canula.setNombre("Cánula");
        canula.setCantidad(200);
        canula = canulaRepository.save(canula);

        var etiquetaDel = new Etiqueta();
        etiquetaDel.setNombre("Etiqueta Del");
        etiquetaDel.setCantidad(200);
        etiquetaDel.setPosicion(PosicionEtiqueta.DELANTERA);
        etiquetaDel = etiquetaRepository.save(etiquetaDel);

        var etiquetaTras = new Etiqueta();
        etiquetaTras.setNombre("Etiqueta Tras");
        etiquetaTras.setCantidad(200);
        etiquetaTras.setPosicion(PosicionEtiqueta.TRASERA);
        etiquetaTras = etiquetaRepository.save(etiquetaTras);

        // Pedir 100 botellas (75 litros) con solo 5 disponibles
        var request = new EmbotellarRequest(
                vino.getId(), barrica.getId(), 100, corcho.getId(), canula.getId(),
                etiquetaDel.getId(), etiquetaTras.getId(), null);

        assertThatThrownBy(() -> embotellarService.embotellar(request))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void trasVaciado_laBarricaDejaDeOfrecerseYNoSePuedeEmbotellarDeElla() {
        var vino = new Vino();
        vino.setNombre("Tempranillo");
        vino.setCoste(new BigDecimal("100"));
        vino = vinoRepository.save(vino);

        var barricaA = new Barrica();
        barricaA.setNombre("A");
        barricaA.setCapacidad(new BigDecimal("225"));
        barricaA.setCantidad(BigDecimal.ZERO);
        barricaA = barricaRepository.save(barricaA);
        var barricaB = new Barrica();
        barricaB.setNombre("B");
        barricaB.setCapacidad(new BigDecimal("225"));
        barricaB.setCantidad(BigDecimal.ZERO);
        barricaB = barricaRepository.save(barricaB);

        // Un vino puede estar en varias barricas.
        barricaService.llenar(barricaA.getId(), new BigDecimal("100"), vino.getId(), null);
        barricaService.llenar(barricaB.getId(), new BigDecimal("50"), vino.getId(), null);
        assertThat(embotellarService.calcularOpciones(vino.getId()).barricas())
                .extracting(o -> o.barrica().nombre()).containsExactly("A", "B");

        barricaService.vaciar(barricaA.getId(), null);

        assertThat(embotellarService.calcularOpciones(vino.getId()).barricas())
                .extracting(o -> o.barrica().nombre()).containsExactly("B");
        var vinoId = vino.getId();
        var idA = barricaA.getId();
        assertThatThrownBy(() -> embotellarService.embotellar(
                new EmbotellarRequest(vinoId, idA, 1, 1L, 1L, 1L, 2L, null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no contiene el vino 'Tempranillo'");
    }
}
