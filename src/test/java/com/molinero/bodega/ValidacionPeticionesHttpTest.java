package com.molinero.bodega;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Validación de las peticiones de tareas y embotellado a través del controlador: 400 con {@code ProblemDetail} y un
 * mensaje por campo en {@code errores}, que es lo que muestran los formularios. Las de ventas están en
 * {@code VentaValidacionIntegrationTest}; las reglas en sí, en {@code ValidacionCantidadesTest} y
 * {@code TareaRequestValidacionTest}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ValidacionPeticionesHttpTest {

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
    void tarea_sinTipoNiFecha() throws Exception {
        enviar("/api/tareas", "{}")
                .andExpect(jsonPath("$.errores", hasItems(
                        startsWith("tipo:"),
                        startsWith("fechaProgramada:"))));
    }

    @Test
    void tarea_llenadoSinBarricaNiVino() throws Exception {
        enviar("/api/tareas", """
                {"tipo": "LLENADO", "fechaProgramada": "2030-01-01T10:00"}
                """)
                .andExpect(jsonPath("$.errores", hasItems(
                        "barricaId: es obligatorio en tareas de tipo LLENADO",
                        "vinoId: es obligatorio en tareas de tipo LLENADO")));
    }

    @Test
    void tarea_litrosEnUnVaciado() throws Exception {
        enviar("/api/tareas", """
                {"tipo": "VACIADO", "fechaProgramada": "2030-01-01T10:00", "barricaId": 1, "litros": 50}
                """)
                .andExpect(jsonPath("$.errores", hasItem("litros: no se usa en tareas de tipo VACIADO")));
    }

    @Test
    void tarea_tipoDesconocido() throws Exception {
        // Un enum que no existe no llega a validarse: falla al leer el JSON.
        mockMvc.perform(post("/api/tareas").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo": "PODA", "fechaProgramada": "2030-01-01T10:00"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void embotellar_sinMaterialesYConCantidadCero() throws Exception {
        enviar("/api/acciones/embotellar", """
                {"vinoId": 1, "barricaId": 1, "cantidadBotellas": 0}
                """)
                .andExpect(jsonPath("$.errores", hasItems(
                        startsWith("cantidadBotellas:"),
                        startsWith("corchoId:"),
                        startsWith("canulaId:"),
                        startsWith("etiquetaDelanteraId:"),
                        startsWith("etiquetaTraseraId:"))));
    }

    @Test
    void embotellar_litrosPorBotellaNegativos() throws Exception {
        enviar("/api/acciones/embotellar", """
                {"vinoId": 1, "barricaId": 1, "cantidadBotellas": 6, "corchoId": 1, "canulaId": 1,
                 "etiquetaDelanteraId": 1, "etiquetaTraseraId": 2, "litrosPorBotella": -0.75}
                """)
                .andExpect(jsonPath("$.errores", hasItem(startsWith("litrosPorBotella:"))));
    }

    private ResultActions enviar(String url, String cuerpo) throws Exception {
        return mockMvc.perform(post(url).header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Error de validación"));
    }
}
