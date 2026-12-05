package com.molinero.bodega.accion;

import com.molinero.bodega.barrica.domain.Barrica;
import com.molinero.bodega.barrica.infrastructure.persistence.BarricaRepository;
import com.molinero.bodega.botella.infrastructure.persistence.BotellaRepository;
import com.molinero.bodega.canula.domain.Canula;
import com.molinero.bodega.canula.infrastructure.persistence.CanulaRepository;
import com.molinero.bodega.corcho.domain.Corcho;
import com.molinero.bodega.corcho.infrastructure.persistence.CorchoRepository;
import com.molinero.bodega.etiqueta.PosicionEtiqueta;
import com.molinero.bodega.etiqueta.domain.Etiqueta;
import com.molinero.bodega.etiqueta.infrastructure.persistence.EtiquetaRepository;
import com.molinero.bodega.vino.domain.Vino;
import com.molinero.bodega.vino.infrastructure.persistence.VinoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Embotellado que falla en el último descuento. Sin {@code @Transactional} de clase: cada llamada confirma o deshace
 * de verdad, así que se comprueba lo que queda en la base de datos y no lo que hay en memoria.
 */
@SpringBootTest(properties = "bodega.scheduler.intervalo-ms=3600000")
class EmbotellarFallidoIntegrationTest {

    @Autowired private EmbotellarService embotellarService;
    @Autowired private BarricaRepository barricaRepository;
    @Autowired private VinoRepository vinoRepository;
    @Autowired private CorchoRepository corchoRepository;
    @Autowired private CanulaRepository canulaRepository;
    @Autowired private EtiquetaRepository etiquetaRepository;
    @Autowired private BotellaRepository botellaRepository;

    @AfterEach
    void limpiar() {
        botellaRepository.deleteAll();
        barricaRepository.deleteAll();
        vinoRepository.deleteAll();
        corchoRepository.deleteAll();
        canulaRepository.deleteAll();
        etiquetaRepository.deleteAll();
    }

    @Test
    void sinEtiquetasTraseras_noDescuentaNadaNiCreaBotellas() {
        var vino = new Vino();
        vino.setNombre("Garnacha");
        vino.setCoste(new BigDecimal("10"));
        vino = vinoRepository.save(vino);

        var barrica = new Barrica();
        barrica.setNombre("Barrica");
        barrica.setCapacidad(new BigDecimal("225"));
        barrica.setCantidad(new BigDecimal("100"));
        barrica.setVinoId(vino.getId());
        barrica = barricaRepository.save(barrica);

        var corcho = corchoRepository.save(corcho(50));
        var canula = canulaRepository.save(canula(50));
        var delantera = etiquetaRepository.save(etiqueta(PosicionEtiqueta.DELANTERA, 50));
        var trasera = etiquetaRepository.save(etiqueta(PosicionEtiqueta.TRASERA, 3));

        // La trasera es lo último que se descuenta: barrica, corcho, cánula y delantera ya se habrían restado.
        var request = new EmbotellarRequest(vino.getId(), barrica.getId(), 10, corcho.getId(), canula.getId(),
                delantera.getId(), trasera.getId(), null);
        assertThatThrownBy(() -> embotellarService.embotellar(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Stock insuficiente");

        assertThat(barricaRepository.findById(barrica.getId()).orElseThrow().getCantidad()).isEqualByComparingTo("100");
        assertThat(corchoRepository.findById(corcho.getId()).orElseThrow().getCantidad()).isEqualTo(50);
        assertThat(canulaRepository.findById(canula.getId()).orElseThrow().getCantidad()).isEqualTo(50);
        assertThat(etiquetaRepository.findById(delantera.getId()).orElseThrow().getCantidad()).isEqualTo(50);
        assertThat(etiquetaRepository.findById(trasera.getId()).orElseThrow().getCantidad()).isEqualTo(3);
        assertThat(botellaRepository.count()).isZero();
    }

    private static Corcho corcho(int cantidad) {
        var c = new Corcho();
        c.setNombre("Corcho");
        c.setCantidad(cantidad);
        return c;
    }

    private static Canula canula(int cantidad) {
        var c = new Canula();
        c.setNombre("Cánula");
        c.setCantidad(cantidad);
        return c;
    }

    private static Etiqueta etiqueta(PosicionEtiqueta posicion, int cantidad) {
        var e = new Etiqueta();
        e.setNombre(posicion.name());
        e.setPosicion(posicion);
        e.setCantidad(cantidad);
        return e;
    }
}
