package com.molinero.bodega.panel;

import com.jayway.jsonpath.JsonPath;
import com.molinero.bodega.barrica.domain.Barrica;
import com.molinero.bodega.barrica.infrastructure.persistence.BarricaRepository;
import com.molinero.bodega.canula.domain.Canula;
import com.molinero.bodega.canula.infrastructure.persistence.CanulaRepository;
import com.molinero.bodega.corcho.domain.Corcho;
import com.molinero.bodega.corcho.infrastructure.persistence.CorchoRepository;
import com.molinero.bodega.producto_enologico.domain.ProductoEnologico;
import com.molinero.bodega.producto_enologico.infrastructure.persistence.ProductoEnologicoRepository;
import com.molinero.bodega.tarea.EstadoTarea;
import com.molinero.bodega.tarea.TipoTarea;
import com.molinero.bodega.tarea.domain.TareaProgramada;
import com.molinero.bodega.tarea.infrastructure.persistence.TareaProgramadaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** La base de datos se comparte entre clases de test: se comprueba lo creado aquí, no totales exactos. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PanelIntegrationTest {

    @Autowired private PanelService panelService;
    @Autowired private MockMvc mockMvc;
    @Autowired private BarricaRepository barricaRepository;
    @Autowired private CorchoRepository corchoRepository;
    @Autowired private CanulaRepository canulaRepository;
    @Autowired private ProductoEnologicoRepository productoRepository;
    @Autowired private TareaProgramadaRepository tareaRepository;

    @Test
    void reuneLasAlertasDeInventarioYDeTareas() {
        barrica("Barrica baja", "20", "25");
        barrica("Barrica llena", "200", "25");
        corcho("Corcho justo", 50, 50);
        corcho("Corcho sobrado", 500, 50);
        corcho("Corcho sin umbral", 0, null);
        canula("Cánula agotada", 0, 10);
        producto("Sulfuroso caducado", 100, LocalDate.now().minusDays(1));
        producto("Levadura por caducar", 100, LocalDate.now().plusDays(10));
        producto("Bentonita lejana", 100, LocalDate.now().plusDays(300));
        tarea(EstadoTarea.ERROR, LocalDateTime.now().minusDays(2), "Fallida");
        tarea(EstadoTarea.PENDIENTE, LocalDate.now().atTime(23, 0), "Esta noche");
        tarea(EstadoTarea.PENDIENTE, LocalDate.now().minusDays(1).atTime(9, 0), "Vencida");
        tarea(EstadoTarea.PENDIENTE, LocalDate.now().plusDays(1).atTime(9, 0), "Mañana");
        tarea(EstadoTarea.COMPLETADA, LocalDate.now().atTime(8, 0), "Hecha");

        var panel = panelService.alertas();

        assertThat(panel.fecha()).isEqualTo(LocalDate.now());
        assertThat(panel.barricasBajoUmbral()).extracting(b -> b.nombre())
                .contains("Barrica baja").doesNotContain("Barrica llena");
        assertThat(panel.stockBajo()).extracting(StockBajo::nombre)
                .contains("Corcho justo", "Cánula agotada")
                .doesNotContain("Corcho sobrado", "Corcho sin umbral");
        // Primero lo que tiene menos margen sobre su umbral.
        assertThat(panel.stockBajo()).extracting(StockBajo::nombre)
                .containsSubsequence("Cánula agotada", "Corcho justo");
        assertThat(panel.stockBajo()).filteredOn(s -> s.nombre().equals("Cánula agotada"))
                .singleElement().extracting(StockBajo::tipo).isEqualTo("canula");
        assertThat(panel.productosCaducados()).extracting(p -> p.nombre()).contains("Sulfuroso caducado");
        assertThat(panel.productosPorCaducar()).extracting(p -> p.nombre())
                .contains("Levadura por caducar").doesNotContain("Bentonita lejana", "Sulfuroso caducado");
        assertThat(panel.tareasConError()).extracting(t -> t.observaciones()).contains("Fallida");
        assertThat(panel.totalTareasConError()).isGreaterThanOrEqualTo(1);
        assertThat(panel.tareasPendientesHoy()).extracting(t -> t.observaciones())
                .contains("Vencida", "Esta noche").doesNotContain("Mañana", "Hecha")
                .containsSubsequence("Vencida", "Esta noche");
    }

    @Test
    void endpointProtegidoYConToken() throws Exception {
        mockMvc.perform(get("/api/panel")).andExpect(status().isUnauthorized());

        var respuesta = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "admin", "password": "admin"}
                                """))
                .andReturn().getResponse().getContentAsString();
        mockMvc.perform(get("/api/panel").header("Authorization", "Bearer " + JsonPath.read(respuesta, "$.token")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fecha").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.stockBajo").isArray())
                .andExpect(jsonPath("$.totalTareasConError").isNumber());
    }

    private void barrica(String nombre, String cantidad, String umbral) {
        var b = new Barrica();
        b.setNombre(nombre);
        b.setCapacidad(new BigDecimal("225"));
        b.setCantidad(new BigDecimal(cantidad));
        b.setUmbralWarning(new BigDecimal(umbral));
        barricaRepository.save(b);
    }

    private void corcho(String nombre, int cantidad, Integer umbral) {
        var c = new Corcho();
        c.setNombre(nombre);
        c.setCantidad(cantidad);
        c.setUmbralWarning(umbral);
        corchoRepository.save(c);
    }

    private void canula(String nombre, int cantidad, Integer umbral) {
        var c = new Canula();
        c.setNombre(nombre);
        c.setCantidad(cantidad);
        c.setUmbralWarning(umbral);
        canulaRepository.save(c);
    }

    private void producto(String nombre, int cantidad, LocalDate caducidad) {
        var p = new ProductoEnologico();
        p.setNombre(nombre);
        p.setCantidad(java.math.BigDecimal.valueOf(cantidad));
        p.setFechaCaducidad(caducidad);
        productoRepository.save(p);
    }

    private void tarea(EstadoTarea estado, LocalDateTime fecha, String observaciones) {
        var t = new TareaProgramada();
        t.setTipo(TipoTarea.LIMPIADO);
        t.setEstado(estado);
        t.setFechaProgramada(fecha);
        t.setObservaciones(observaciones);
        tareaRepository.save(t);
    }
}
