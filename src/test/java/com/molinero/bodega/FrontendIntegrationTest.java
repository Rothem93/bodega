package com.molinero.bodega;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** El frontend empaquetado en el jar: rutas del SPA a index.html sin token, la API sigue protegida. */
@SpringBootTest
@AutoConfigureMockMvc
class FrontendIntegrationTest {

    @Autowired private MockMvc mockMvc;

    @Test
    void raizYRutasDelSpa_devuelvenIndexSinToken() throws Exception {
        // La raíz la atiende la página de bienvenida de Spring Boot, que reenvía (forward) a index.html.
        mockMvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl("index.html"));
        for (var ruta : new String[]{"/index.html", "/vinos", "/tareas", "/catalogo/algo"}) {
            mockMvc.perform(get(ruta).queryParam("estado", "ERROR"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("<app-root>")));
        }
    }

    @Test
    void ficheroQueNoExiste_da404() throws Exception {
        mockMvc.perform(get("/chunk-NOEXISTE.js")).andExpect(status().isNotFound());
    }

    @Test
    void apiSinToken_sigueDando401() throws Exception {
        mockMvc.perform(get("/api/vinos")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/no-existe")).andExpect(status().isUnauthorized());
    }

    @Test
    void rutasDeApi_noSeTratanComoDelSpa() {
        org.assertj.core.api.Assertions.assertThat(FrontendConfig.esRutaDelSpa("api/no-existe")).isFalse();
        org.assertj.core.api.Assertions.assertThat(FrontendConfig.esRutaDelSpa("api")).isFalse();
        org.assertj.core.api.Assertions.assertThat(FrontendConfig.esRutaDelSpa("assets/logo.png")).isFalse();
        org.assertj.core.api.Assertions.assertThat(FrontendConfig.esRutaDelSpa("ventas")).isTrue();
        org.assertj.core.api.Assertions.assertThat(FrontendConfig.esRutaDelSpa("apicultura")).isTrue();
    }
}
