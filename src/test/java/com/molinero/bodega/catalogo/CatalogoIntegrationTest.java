package com.molinero.bodega.catalogo;

import com.jayway.jsonpath.JsonPath;
import com.molinero.bodega.barrica.domain.Barrica;
import com.molinero.bodega.barrica.infrastructure.persistence.BarricaRepository;
import com.molinero.bodega.botella.domain.Botella;
import com.molinero.bodega.botella.infrastructure.persistence.BotellaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CatalogoIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private BarricaRepository barricaRepository;
    @Autowired private BotellaRepository botellaRepository;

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
    void listaLosCatalogosDisponibles() throws Exception {
        mockMvc.perform(get("/api/catalogo").header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(TipoCatalogo.values().length)))
                .andExpect(jsonPath("$[0].ruta").value("tipos-uva"));
    }

    @Test
    void mismaRutaQueAntes_conElCatalogoInicialOrdenadoPorNombre() throws Exception {
        mockMvc.perform(get("/api/catalogo/tipos-uva").header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(15))
                .andExpect(jsonPath("$.content[0].nombre").value("Airén"));
    }

    @Test
    void catalogoDesconocido_da404() throws Exception {
        mockMvc.perform(get("/api/catalogo/tipos-queso").header("Authorization", authorization))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Catálogo no encontrado: tipos-queso"));
    }

    @Test
    void crearRenombrarYBorrar() throws Exception {
        var creado = mockMvc.perform(post("/api/catalogo/tipos-corcho").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"nombre": "  Microaglomerado  "}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Microaglomerado"))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(creado, "$.id");

        mockMvc.perform(put("/api/catalogo/tipos-corcho/" + id).header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"nombre": "Micro"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Micro"));

        mockMvc.perform(delete("/api/catalogo/tipos-corcho/" + id).header("Authorization", authorization))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/catalogo/tipos-corcho/" + id).header("Authorization", authorization))
                .andExpect(status().isNotFound());
    }

    @Test
    void borrarUnTipoEnUso_da409ConQuienLoUsa() throws Exception {
        var creado = mockMvc.perform(post("/api/catalogo/tipos-barrica").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"nombre": "Castaño"}
                                """))
                .andReturn().getResponse().getContentAsString();
        Long id = ((Integer) JsonPath.read(creado, "$.id")).longValue();
        var barrica = new Barrica();
        barrica.setNombre("B");
        barrica.setCapacidad(new BigDecimal("225"));
        barrica.setCantidad(BigDecimal.ZERO);
        barrica.setTipoBarricaId(id);
        barricaRepository.save(barrica);
        var botella = new Botella();
        botella.setCantidad(6);
        botella.setTipoBarricaId(id);
        botellaRepository.save(botella);

        mockMvc.perform(delete("/api/catalogo/tipos-barrica/" + id).header("Authorization", authorization))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("'Castaño'")))
                .andExpect(jsonPath("$.detail", containsString("barricas: 1")))
                .andExpect(jsonPath("$.detail", containsString("botellas: 1")));
    }

    @Test
    void mismoIdEnOtroCatalogo_noCuentaComoUso() throws Exception {
        // Una barrica con tipo de barrica 1 no impide borrar el tipo de corcho 1.
        var barrica = new Barrica();
        barrica.setNombre("B");
        barrica.setCapacidad(new BigDecimal("225"));
        barrica.setCantidad(BigDecimal.ZERO);
        barrica.setTipoBarricaId(1L);
        barricaRepository.save(barrica);

        mockMvc.perform(delete("/api/catalogo/tipos-corcho/1").header("Authorization", authorization))
                .andExpect(status().isNoContent());
    }
}
