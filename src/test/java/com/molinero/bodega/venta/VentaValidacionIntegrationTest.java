package com.molinero.bodega.venta;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class VentaValidacionIntegrationTest {

    @Autowired private MockMvc mockMvc;

    private String authorization;

    @BeforeEach
    void login() throws Exception {
        var respuesta = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "admin", "password": "admin"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        authorization = "Bearer " + JsonPath.read(respuesta, "$.token");
    }

    @Test
    void crearVenta_cantidadNegativa_devuelve400() throws Exception {
        mockMvc.perform(post("/api/ventas")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"botellaId": 1, "cantidad": -5, "precioUnitario": 12.50}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores", hasItem(startsWith("cantidad:"))));
    }

    @Test
    void crearVenta_precioNegativo_devuelve400() throws Exception {
        mockMvc.perform(post("/api/ventas")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"botellaId": 1, "cantidad": 2, "precioUnitario": -1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores", hasItem(startsWith("precioUnitario:"))));
    }
}
