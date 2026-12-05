package com.molinero.bodega.seguridad;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** La app híbrida llama a la API desde el origen de su WebView, distinto del backend: el preflight debe pasar. */
@SpringBootTest
@AutoConfigureMockMvc
class CorsAppMovilTest {

    @Autowired private MockMvc mockMvc;

    @Test
    void origenesDeLaAppHibrida_pasanElPreflight() throws Exception {
        for (var origen : new String[]{"https://localhost", "capacitor://localhost", "http://localhost:4200"}) {
            mockMvc.perform(options("/api/vinos")
                            .header("Origin", origen)
                            .header("Access-Control-Request-Method", "GET")
                            .header("Access-Control-Request-Headers", "authorization"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", origen));
        }
    }

    @Test
    void otroOrigen_seRechaza() throws Exception {
        mockMvc.perform(options("/api/vinos")
                        .header("Origin", "https://otro.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
