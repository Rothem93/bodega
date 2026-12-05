package com.molinero.bodega;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Healthcheck para Docker y el proxy: abierto y sin detalles; el resto de Actuator no queda expuesto. */
@SpringBootTest
@AutoConfigureMockMvc
class ActuatorIntegrationTest {

    @Autowired private MockMvc mockMvc;

    @Test
    void health_respondeSinTokenYSinDetalles() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
        mockMvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
    }

    @Test
    void otrosEndpointsDeActuator_noSeSirvenSinToken() throws Exception {
        for (var ruta : new String[]{"/actuator", "/actuator/env", "/actuator/beans", "/actuator/configprops"}) {
            mockMvc.perform(get(ruta)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void otrosEndpointsDeActuator_noEstanExpuestosNiConToken() throws Exception {
        mockMvc.perform(get("/actuator/env").with(org.springframework.security.test.web.servlet.request
                        .SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("propertySources"))));
    }
}
