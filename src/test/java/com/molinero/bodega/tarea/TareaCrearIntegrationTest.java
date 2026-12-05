package com.molinero.bodega.tarea;

import com.jayway.jsonpath.JsonPath;
import com.molinero.bodega.tarea.infrastructure.persistence.TareaProgramadaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "bodega.scheduler.intervalo-ms=3600000")
@AutoConfigureMockMvc
class TareaCrearIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TareaProgramadaRepository tareaRepository;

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
    void vaciadoSinBarrica_devuelve400() throws Exception {
        long antes = tareaRepository.count();

        mockMvc.perform(post("/api/tareas")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo": "VACIADO", "fechaProgramada": "2030-01-01T10:00:00"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores", hasItem(startsWith("barricaId:"))));

        assertThat(tareaRepository.count()).isEqualTo(antes);
    }

    @Test
    void embotelladoIncompleto_devuelve400ConLosCamposQueFaltan() throws Exception {
        mockMvc.perform(post("/api/tareas")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo": "EMBOTELLADO", "fechaProgramada": "2030-01-01T10:00:00", "vinoId": 1, "cantidadBotellas": 12}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores", hasItems(
                        startsWith("barricaId:"), startsWith("corchoId:"), startsWith("canulaId:"),
                        startsWith("etiquetaDelanteraId:"), startsWith("etiquetaTraseraId:"))));
    }

    @Test
    void vaciadoDeBarricaInexistente_devuelve404() throws Exception {
        long antes = tareaRepository.count();

        mockMvc.perform(post("/api/tareas")
                        .header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo": "VACIADO", "fechaProgramada": "2030-01-01T10:00:00", "barricaId": 999999}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Barrica no encontrada: 999999"));

        assertThat(tareaRepository.count()).isEqualTo(antes);
    }
}
