package com.molinero.bodega.venta;

import com.molinero.bodega.botella.domain.Botella;
import com.molinero.bodega.botella.infrastructure.persistence.BotellaRepository;
import com.molinero.bodega.venta.domain.Venta;
import com.molinero.bodega.venta.infrastructure.persistence.VentaRepository;
import com.molinero.bodega.vino.domain.Vino;
import com.molinero.bodega.vino.infrastructure.persistence.VinoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@Transactional
class VentaConsultaIntegrationTest {

    @Autowired private VentaService ventaService;
    @Autowired private VentaRepository ventaRepository;
    @Autowired private BotellaRepository botellaRepository;
    @Autowired private VinoRepository vinoRepository;

    private static final LocalDate DESDE = LocalDate.of(2020, 1, 1);
    private static final LocalDate HASTA = LocalDate.of(2020, 2, 29);

    private Long botellaRioja;
    private Long botellaAlbarino;

    @BeforeEach
    void datos() {
        botellaRioja = botella(vino("Rioja"));
        botellaAlbarino = botella(vino("Albariño"));
        var botellaSinVino = botella(null);

        venta(botellaRioja, 2, "10.00", LocalDateTime.of(2020, 1, 5, 10, 0));
        venta(botellaRioja, 3, "12.00", LocalDateTime.of(2020, 1, 20, 10, 0));
        venta(botellaAlbarino, 1, "9.50", LocalDateTime.of(2020, 1, 31, 23, 0));
        venta(botellaRioja, 4, "10.00", LocalDateTime.of(2020, 2, 29, 18, 0));
        venta(botellaSinVino, 1, "5.00", LocalDateTime.of(2020, 2, 10, 9, 0));
        venta(botellaRioja, 100, "1.00", LocalDateTime.of(2020, 3, 1, 0, 0)); // fuera del rango
    }

    @Test
    void buscar_porFechasYBotella() {
        assertThat(ventaService.buscar(DESDE, HASTA, null, PageRequest.of(0, 20)).getTotalElements()).isEqualTo(5);
        assertThat(ventaService.buscar(DESDE, HASTA, botellaRioja, PageRequest.of(0, 20)).getContent())
                .extracting(VentaResponse::cantidad).containsExactlyInAnyOrder(2, 3, 4);
    }

    @Test
    void resumen_agrupaPorMesYVino() {
        var resumen = ventaService.resumen(DESDE, HASTA);

        assertThat(resumen.unidades()).isEqualTo(11);
        assertThat(resumen.importe()).isEqualByComparingTo("110.50"); // 20 + 36 + 9,50 + 40 + 5
        assertThat(resumen.lineas())
                .extracting(VentaResumenResponse.Linea::periodo, VentaResumenResponse.Linea::vino,
                        VentaResumenResponse.Linea::unidades)
                .containsExactly(
                        tuple("2020-01", "Albariño", 1),
                        tuple("2020-01", "Rioja", 5),
                        tuple("2020-02", "Rioja", 4),
                        tuple("2020-02", "Sin vino", 1));
        assertThat(resumen.lineas().get(1).importe()).isEqualByComparingTo("56.00");
    }

    @Test
    void resumen_sinVentasEnElRango() {
        var resumen = ventaService.resumen(LocalDate.of(1999, 1, 1), LocalDate.of(1999, 12, 31));

        assertThat(resumen.unidades()).isZero();
        assertThat(resumen.importe()).isEqualByComparingTo("0");
        assertThat(resumen.lineas()).isEmpty();
    }

    private Long vino(String nombre) {
        var vino = new Vino();
        vino.setNombre(nombre);
        vino.setCoste(BigDecimal.ONE);
        return vinoRepository.save(vino).getId();
    }

    private Long botella(Long vinoId) {
        var botella = new Botella();
        botella.setCantidad(100);
        botella.setVinoId(vinoId);
        return botellaRepository.save(botella).getId();
    }

    private void venta(Long botellaId, int cantidad, String precio, LocalDateTime fecha) {
        var venta = new Venta();
        venta.setBotellaId(botellaId);
        venta.setCantidad(cantidad);
        venta.setPrecioUnitario(new BigDecimal(precio));
        venta.setFecha(fecha);
        ventaRepository.save(venta);
    }
}
