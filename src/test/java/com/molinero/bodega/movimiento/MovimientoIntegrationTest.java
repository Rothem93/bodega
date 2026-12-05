package com.molinero.bodega.movimiento;

import com.jayway.jsonpath.JsonPath;
import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.canula.CanulaRequest;
import com.molinero.bodega.canula.CanulaService;
import com.molinero.bodega.corcho.CorchoRequest;
import com.molinero.bodega.corcho.CorchoService;
import com.molinero.bodega.etiqueta.EtiquetaRequest;
import com.molinero.bodega.etiqueta.EtiquetaService;
import com.molinero.bodega.etiqueta.PosicionEtiqueta;
import com.molinero.bodega.vino.VinoRequest;
import com.molinero.bodega.vino.VinoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Historial de movimientos de stock, entradas y ajustes, y la versión de las fichas (If-Match). */
@SpringBootTest(properties = "bodega.scheduler.intervalo-ms=3600000")
@AutoConfigureMockMvc
@Transactional
class MovimientoIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private MovimientoService movimientoService;
    @Autowired private CorchoService corchoService;
    @Autowired private CanulaService canulaService;
    @Autowired private EtiquetaService etiquetaService;
    @Autowired private BarricaService barricaService;
    @Autowired private VinoService vinoService;

    private String authorization;

    @BeforeEach
    void login() throws Exception {
        var respuesta = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "admin", "password": "admin"}
                                """))
                .andReturn().getResponse().getContentAsString();
        authorization = "Bearer " + JsonPath.read(respuesta, "$.token");
    }

    @Test
    void altaEntradaYAjuste_quedanEnElHistorialConUsuarioYReferencia() throws Exception {
        Integer id = JsonPath.read(peticion(post("/api/corchos"), """
                {"nombre": "Natural 45", "cantidad": 100}
                """).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");

        peticion(post("/api/movimientos/entrada"), """
                {"tipo": "CORCHO", "entidadId": %d, "cantidad": 50, "referencia": "Albarán 7"}
                """.formatted(id))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.motivo").value("ENTRADA"))
                .andExpect(jsonPath("$.cantidad").value(50))
                .andExpect(jsonPath("$.cantidadResultante").value(150))
                .andExpect(jsonPath("$.nombreEntidad").value("Natural 45"));

        peticion(post("/api/movimientos/ajuste"), """
                {"tipo": "CORCHO", "entidadId": %d, "cantidadContada": 140, "observaciones": "Recuento de diciembre"}
                """.formatted(id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.motivo").value("AJUSTE"))
                .andExpect(jsonPath("$.cantidad").value(-10));

        assertThat(corchoService.findById(id.longValue()).cantidad()).isEqualTo(140);
        mockMvc.perform(get("/api/movimientos").header("Authorization", authorization)
                        .queryParam("tipo", "CORCHO").queryParam("entidadId", id.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                // Más recientes primero
                .andExpect(jsonPath("$.content[0].motivo").value("AJUSTE"))
                .andExpect(jsonPath("$.content[0].observaciones").value("Recuento de diciembre"))
                .andExpect(jsonPath("$.content[1].referencia").value("Albarán 7"))
                .andExpect(jsonPath("$.content[2].motivo").value("ALTA"))
                .andExpect(jsonPath("$.content[2].usuario").value("admin"));
    }

    @Test
    void cantidadesNoValidas_seRechazan() throws Exception {
        var corcho = corchoService.create(new CorchoRequest("Corcho", 10, null, null, null)).id();
        peticion(post("/api/movimientos/entrada"), """
                {"tipo": "CORCHO", "entidadId": %d, "cantidad": 2.5}
                """.formatted(corcho))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("La cantidad de corcho debe ser un número entero de unidades"));
        peticion(post("/api/movimientos/ajuste"), """
                {"tipo": "CORCHO", "entidadId": %d, "cantidadContada": 5}
                """.formatted(corcho))
                .andExpect(status().isBadRequest());  // sin observaciones
        peticion(post("/api/movimientos/entrada"), """
                {"tipo": "CORCHO", "entidadId": 999999, "cantidad": 5}
                """).andExpect(status().isNotFound());
        assertThat(corchoService.findById(corcho).cantidad()).isEqualTo(10);
    }

    @Test
    void barrica_noAdmiteEntradas_yElAjusteRespetaCapacidadYVino() throws Exception {
        var vino = vinoService.create(new VinoRequest("Tempranillo", null, BigDecimal.ONE, null, null, null, null)).id();
        var conVino = barricaService.create(barrica("Con vino", "100", vino)).id();
        var vacia = barricaService.create(barrica("Vacía", "0", null)).id();

        peticion(post("/api/movimientos/entrada"), """
                {"tipo": "BARRICA", "entidadId": %d, "cantidad": 10}
                """.formatted(conVino)).andExpect(status().isConflict());
        peticion(post("/api/movimientos/ajuste"), """
                {"tipo": "BARRICA", "entidadId": %d, "cantidadContada": 300, "observaciones": "x"}
                """.formatted(conVino)).andExpect(status().isConflict());
        peticion(post("/api/movimientos/ajuste"), """
                {"tipo": "BARRICA", "entidadId": %d, "cantidadContada": 10, "observaciones": "x"}
                """.formatted(vacia)).andExpect(status().isConflict());

        // Merma por evaporación: litros con decimales
        peticion(post("/api/movimientos/ajuste"), """
                {"tipo": "BARRICA", "entidadId": %d, "cantidadContada": 98.5, "observaciones": "Merma"}
                """.formatted(conVino))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidad").value(-1.5));
    }

    @Test
    void tareasDeBarrica_apuntanLlenadoVaciadoYLimpiezaConSuReferencia() {
        var vino = vinoService.create(new VinoRequest("Garnacha", null, BigDecimal.ONE, null, null, null, null)).id();
        var barrica = barricaService.create(barrica("B1", "0", null)).id();

        barricaService.llenar(barrica, new BigDecimal("200"), vino, "Tarea #1");
        barricaService.vaciar(barrica, "Tarea #2");
        barricaService.llenar(barrica, new BigDecimal("50"), vino, "Tarea #3");
        barricaService.limpiar(barrica, "Tarea #4");

        var historial = historial(TipoStock.BARRICA, barrica);
        assertThat(historial).extracting(MovimientoResponse::motivo).containsExactly(
                MotivoMovimiento.LIMPIEZA, MotivoMovimiento.LLENADO, MotivoMovimiento.VACIADO, MotivoMovimiento.LLENADO);
        assertThat(historial).extracting(MovimientoResponse::referencia)
                .containsExactly("Tarea #4", "Tarea #3", "Tarea #2", "Tarea #1");
        assertThat(historial.getFirst().cantidad()).isEqualByComparingTo("-50");
        // Sin petición HTTP (el scheduler) firma "sistema"
        assertThat(historial.getFirst().usuario()).isEqualTo("sistema");
    }

    @Test
    void embotellado_apuntaTodosLosMaterialesConLaMismaReferencia_yLaSumaCuadraConElStock() throws Exception {
        var vino = vinoService.create(new VinoRequest("Rioja", null, BigDecimal.ONE, null, null, null, null)).id();
        var barrica = barricaService.create(barrica("B-emb", "100", vino)).id();
        var corcho = corchoService.create(new CorchoRequest("Corcho", 100, null, null, null)).id();
        var canula = canulaService.create(new CanulaRequest("Cánula", 100, null, null, null)).id();
        var delantera = etiquetaService.create(new EtiquetaRequest("Frontal", 100, null, PosicionEtiqueta.DELANTERA, null, null)).id();
        var trasera = etiquetaService.create(new EtiquetaRequest("Contra", 100, null, PosicionEtiqueta.TRASERA, null, null)).id();

        Integer botella = JsonPath.read(peticion(post("/api/acciones/embotellar"), """
                {"vinoId": %d, "barricaId": %d, "cantidadBotellas": 12, "corchoId": %d, "canulaId": %d,
                 "etiquetaDelanteraId": %d, "etiquetaTraseraId": %d}
                """.formatted(vino, barrica, corcho, canula, delantera, trasera))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");

        var referencia = "12 botellas de 'Rioja' (barrica 'B-emb')";
        var embotellado = movimientoService.buscar(null, null, MotivoMovimiento.EMBOTELLADO, null, null, Pageable.unpaged())
                .getContent();
        assertThat(embotellado).hasSize(6).allMatch(m -> referencia.equals(m.referencia()));
        assertThat(ultimo(TipoStock.BARRICA, barrica).cantidad()).isEqualByComparingTo("-9");
        assertThat(ultimo(TipoStock.BOTELLA, botella.longValue()).cantidad()).isEqualByComparingTo("12");

        assertThat(suma(TipoStock.CORCHO, corcho)).isEqualByComparingTo("88");
        assertThat(suma(TipoStock.BARRICA, barrica)).isEqualByComparingTo(barricaService.findById(barrica).cantidad());
    }

    @Test
    void ventaYSuBorrado_apuntanVentaYVentaAnulada() throws Exception {
        Integer botella = JsonPath.read(peticion(post("/api/botellas"), """
                {"cantidad": 20}
                """).andReturn().getResponse().getContentAsString(), "$.id");
        Integer venta = JsonPath.read(peticion(post("/api/ventas"), """
                {"botellaId": %d, "cantidad": 3, "precioUnitario": 10}
                """.formatted(botella)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");

        assertThat(ultimo(TipoStock.BOTELLA, botella.longValue()).referencia()).isEqualTo("Venta #" + venta);
        mockMvc.perform(delete("/api/ventas/" + venta).header("Authorization", authorization))
                .andExpect(status().isNoContent());

        var ultimo = ultimo(TipoStock.BOTELLA, botella.longValue());
        assertThat(ultimo.motivo()).isEqualTo(MotivoMovimiento.VENTA_ANULADA);
        assertThat(ultimo.cantidadResultante()).isEqualByComparingTo("20");
    }

    @Test
    void editarConUnaVersionAntigua_da409_yConLaActualGuardaYApuntaLaEdicion() throws Exception {
        var creado = corchoService.create(new CorchoRequest("Corcho", 10, null, null, null));

        var editado = peticion(put("/api/corchos/" + creado.id()).header("If-Match", creado.version()), """
                {"nombre": "Corcho", "cantidad": 12}
                """).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Integer versionNueva = JsonPath.read(editado, "$.version");
        assertThat(versionNueva.longValue()).isGreaterThan(creado.version());
        assertThat(ultimo(TipoStock.CORCHO, creado.id()).motivo()).isEqualTo(MotivoMovimiento.EDICION);

        // Otro formulario abierto antes de la edición
        peticion(put("/api/corchos/" + creado.id()).header("If-Match", creado.version()), """
                {"nombre": "Pisado", "cantidad": 1}
                """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("ha cambiado desde que abriste la ficha")));
        assertThat(corchoService.findById(creado.id()).nombre()).isEqualTo("Corcho");

        // Sin cabecera se guarda como antes (clientes antiguos)
        peticion(put("/api/corchos/" + creado.id()), """
                {"nombre": "Sin versión", "cantidad": 12}
                """).andExpect(status().isOk());
    }

    @Test
    void cambiosInternos_rechazanCantidadesNoPositivas() {
        var corcho = corchoService.create(new CorchoRequest("Corcho", 10, null, null, null)).id();
        var origen = OrigenMovimiento.de(MotivoMovimiento.AJUSTE);
        assertThatThrownBy(() -> corchoService.incrementarCantidad(corcho, 0, origen)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> corchoService.fijarCantidad(corcho, -1, origen)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> corchoService.decrementarCantidad(corcho, 11, origen)).isInstanceOf(IllegalStateException.class);
        assertThat(historial(TipoStock.CORCHO, corcho)).hasSize(1);
    }

    private ResultActions peticion(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder builder,
                                   String json) throws Exception {
        return mockMvc.perform(builder.header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private List<MovimientoResponse> historial(TipoStock tipo, Long id) {
        return movimientoService.buscar(tipo, id, null, null, null,
                org.springframework.data.domain.PageRequest.of(0, 50,
                        org.springframework.data.domain.Sort.by("id").descending())).getContent();
    }

    private MovimientoResponse ultimo(TipoStock tipo, Long id) {
        return historial(tipo, id).getFirst();
    }

    private BigDecimal suma(TipoStock tipo, Long id) {
        return historial(tipo, id).stream().map(MovimientoResponse::cantidad).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BarricaRequest barrica(String nombre, String cantidad, Long vinoId) {
        return new BarricaRequest(nombre, new BigDecimal("225"), new BigDecimal(cantidad), null, null, null, null,
                null, vinoId, null);
    }
}
