package com.molinero.bodega.venta;

import com.jayway.jsonpath.JsonPath;
import com.molinero.bodega.botella.domain.Botella;
import com.molinero.bodega.botella.infrastructure.persistence.BotellaRepository;
import com.molinero.bodega.venta.infrastructure.persistence.VentaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Venta y borrado de venta por HTTP, sin {@code @Transactional} de clase: cada petición confirma su transacción y el
 * stock se comprueba leyendo de nuevo la base de datos.
 */
@SpringBootTest(properties = "bodega.scheduler.intervalo-ms=3600000")
@AutoConfigureMockMvc
class VentaFlujoIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private BotellaRepository botellaRepository;
    @Autowired private VentaRepository ventaRepository;

    private String authorization;
    private Long botellaId;

    @BeforeEach
    void preparar() throws Exception {
        var respuesta = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "admin", "password": "admin"}
                                """))
                .andReturn().getResponse().getContentAsString();
        authorization = "Bearer " + JsonPath.read(respuesta, "$.token");

        var botella = new Botella();
        botella.setCantidad(10);
        botellaId = botellaRepository.save(botella).getId();
    }

    @AfterEach
    void limpiar() {
        ventaRepository.deleteAll();
        botellaRepository.deleteAll();
    }

    @Test
    void venderYBorrarLaVenta_descuentaYDevuelveElStock() throws Exception {
        var creada = mockMvc.perform(post("/api/ventas").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"botellaId": %d, "cantidad": 3, "precioUnitario": 12.50}
                                """.formatted(botellaId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.precioTotal").value(37.5))
                .andReturn().getResponse().getContentAsString();
        Integer ventaId = JsonPath.read(creada, "$.id");

        assertThat(stock()).isEqualTo(7);
        assertThat(ventaRepository.count()).isEqualTo(1);

        mockMvc.perform(delete("/api/ventas/" + ventaId).header("Authorization", authorization))
                .andExpect(status().isNoContent());

        assertThat(stock()).isEqualTo(10);
        assertThat(ventaRepository.count()).isZero();
    }

    @Test
    void ventaSinStockSuficiente_da409YNoDejaNadaGuardado() throws Exception {
        mockMvc.perform(post("/api/ventas").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"botellaId": %d, "cantidad": 11, "precioUnitario": 12.50}
                                """.formatted(botellaId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("Stock insuficiente")));

        assertThat(stock()).isEqualTo(10);
        assertThat(ventaRepository.count()).isZero();
    }

    @Test
    void borrarVentaInexistente_da404SinTocarStock() throws Exception {
        mockMvc.perform(delete("/api/ventas/999999").header("Authorization", authorization))
                .andExpect(status().isNotFound());

        assertThat(stock()).isEqualTo(10);
    }

    private int stock() {
        return botellaRepository.findById(botellaId).orElseThrow().getCantidad();
    }
}
