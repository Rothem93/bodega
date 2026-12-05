package com.molinero.bodega.seguridad;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Un error del cliente con token válido no debe acabar en 401 (antes Spring lo reenviaba a /error, protegido). */
@SpringBootTest
@AutoConfigureMockMvc
class ErroresDeParametroTest {

    @Autowired private MockMvc mockMvc;
    private String authorization;

    @BeforeEach
    void login() throws Exception {
        var respuesta = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "admin", "password": "admin"}
                                """))
                .andReturn().getResponse().getContentAsString();
        authorization = "Bearer " + JsonPath.read(respuesta, "$.token");
    }

    @Test
    void enumNoValido_da400ConElParametro() throws Exception {
        mockMvc.perform(get("/api/tareas").param("estado", "RARO").header("Authorization", authorization))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Valor no válido para el parámetro 'estado'"));
    }

    @Test
    void fechaMalFormada_da400() throws Exception {
        mockMvc.perform(get("/api/ventas").param("desde", "10-01-2030").header("Authorization", authorization))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Valor no válido para el parámetro 'desde'"));
    }

    @Test
    void filtrosValidos_da200() throws Exception {
        mockMvc.perform(get("/api/tareas").param("estado", "ERROR").param("desde", "2030-01-01")
                        .header("Authorization", authorization))
                .andExpect(status().isOk());
    }
}
