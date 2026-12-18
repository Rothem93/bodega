package com.molinero.bodega.exportacion;

import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.TipoRecipiente;
import com.molinero.bodega.botella.BotellaRequest;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.corcho.CorchoRequest;
import com.molinero.bodega.corcho.CorchoService;
import com.molinero.bodega.venta.VentaRequest;
import com.molinero.bodega.venta.VentaService;
import com.molinero.bodega.vino.VinoRequest;
import com.molinero.bodega.vino.VinoService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ExportacionIntegrationTest {

    @Autowired private ExportacionService exportacion;
    @Autowired private BarricaService barricaService;
    @Autowired private VinoService vinoService;
    @Autowired private BotellaService botellaService;
    @Autowired private CorchoService corchoService;
    @Autowired private VentaService ventaService;
    @Autowired private MockMvc mvc;

    @Test
    void existencias_conComaDecimalPuntoYComaYTextosProtegidosContraFormulas() {
        var vino = vinoService.create(new VinoRequest("Rioja; Reserva", null, BigDecimal.TEN, null, null, null, null)).id();
        var barrica = barricaService.create(new BarricaRequest("EXP-1", new BigDecimal("225"), BigDecimal.ZERO, null, null,
                null, new BigDecimal("50"), null, null, null, TipoRecipiente.DEPOSITO)).id();
        barricaService.llenar(barrica, new BigDecimal("12.5"), vino, "Prueba");
        corchoService.create(new CorchoRequest("=HIPERVINCULO(\"x\")", 3, 10, null, null));

        var csv = texto(exportacion.existencias());

        assertThat(csv).startsWith("\uFEFFTipo;Id;Nombre;");
        assertThat(lineaCon(csv, "EXP-1"))
                .startsWith("Depósito;" + barrica + ";EXP-1;;12,5;L;50;Sí;\"Rioja; Reserva\";225;");
        assertThat(lineaCon(csv, "HIPERVINCULO")).contains(";\"'=HIPERVINCULO(\"\"x\"\")\";").contains(";3;unidades;10;Sí;");
        assertThat(csv).contains("\r\n");
    }

    @Test
    void ventas_filtraPorFechaYSumaElTotal() {
        var vino = vinoService.create(new VinoRequest("Vino EXP", null, BigDecimal.TEN, null, null, null, null)).id();
        var botella = botellaService.create(new BotellaRequest(LocalDateTime.now(), null, 20, vino, null, null, null, null,
                null, null, null, null)).id();
        ventaService.create(new VentaRequest(botella, 2, new BigDecimal("12.50"), "Feria"));
        ventaService.create(new VentaRequest(botella, 1, new BigDecimal("9.99"), null));

        var csv = texto(exportacion.ventas(LocalDate.now(), LocalDate.now()));

        assertThat(csv.lines().filter(l -> l.contains("Vino EXP"))).hasSize(2);
        assertThat(lineaCon(csv, "Feria")).contains(";Vino EXP;2;12,5;25;Feria");
        assertThat(csv.lines().filter(l -> l.startsWith("Total;"))).containsExactly("Total;;;;3;;34,99;");
        assertThat(texto(exportacion.ventas(LocalDate.now().plusDays(1), null)).lines()).hasSize(1);
    }

    @Test
    void porHttp_devuelveUnFicheroCsvConNombre() throws Exception {
        var login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"admin\", \"password\": \"admin\"}"))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(get("/api/exportar/movimientos").param("tipo", "CORCHO").param("desde", "2026-01-01")
                        .header("Authorization", "Bearer " + JsonPath.read(login, "$.token")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.startsWith("attachment; filename=\"movimientos_2026-01-01_")));
    }

    private static String texto(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static String lineaCon(String csv, String trozo) {
        return Arrays.stream(csv.split("\r\n")).filter(l -> l.contains(trozo)).findFirst().orElseThrow();
    }
}
