package com.molinero.bodega.seguridad;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MockMvc no monta el servlet de la consola, así que aquí solo se comprueba la seguridad: si deja pasar la petición
 * (cualquier estado distinto de 401) o la corta.
 */
class ConsolaH2SeguridadTest {

    @Nested
    @SpringBootTest
    @AutoConfigureMockMvc
    class ConConsolaActivada {

        @Autowired private MockMvc mockMvc;

        @Test
        void laSeguridadDejaPasarSinToken() throws Exception {
            var respuesta = mockMvc.perform(get("/h2-console/")).andReturn().getResponse();

            assertThat(respuesta.getStatus()).isNotEqualTo(401);
            assertThat(respuesta.getHeader("X-Frame-Options")).isEqualTo("SAMEORIGIN");
        }
    }

    @Nested
    @SpringBootTest(properties = "spring.h2.console.enabled=false")
    @AutoConfigureMockMvc
    class ConConsolaDesactivada {

        @Autowired private MockMvc mockMvc;

        @Test
        void exigeToken() throws Exception {
            mockMvc.perform(get("/h2-console/"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string("X-Frame-Options", "DENY"));
        }

        @Test
        void elRestoDeLaApiSigueIgual() throws Exception {
            mockMvc.perform(get("/api/vinos")).andExpect(status().isUnauthorized());
        }
    }
}
