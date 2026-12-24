package com.molinero.bodega.tarea;

import com.jayway.jsonpath.JsonPath;
import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.TipoRecipiente;
import com.molinero.bodega.vino.VinoRequest;
import com.molinero.bodega.vino.VinoService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "bodega.scheduler.intervalo-ms=3600000")
@AutoConfigureMockMvc
@Transactional
class TareaEditarIntegrationTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2030, 1, 1, 10, 0);

    @Autowired private MockMvc mockMvc;
    @Autowired private TareaService tareaService;
    @Autowired private BarricaService barricaService;
    @Autowired private VinoService vinoService;

    @Test
    void pendiente_cambiaDeFechaRecipienteYTipo_porHttp() throws Exception {
        var a = barrica("Editar A");
        var b = barrica("Editar B");
        var vino = vinoService.create(new VinoRequest("Vino editar", null, BigDecimal.TEN, null, null, null, null)).id();
        var tarea = tareaService.crear(peticion(TipoTarea.LLENADO, FECHA, a, vino, new BigDecimal("50")));

        mockMvc.perform(put("/api/tareas/" + tarea.id())
                        .header("Authorization", "Bearer " + token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo": "LIMPIADO", "fechaProgramada": "2030-02-03T08:30:00", "barricaId": %d,
                                 "observaciones": "Con agua caliente"}
                                """.formatted(b)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));

        var editada = tareaService.findById(tarea.id());
        assertThat(editada.tipo()).isEqualTo(TipoTarea.LIMPIADO);
        assertThat(editada.fechaProgramada()).isEqualTo(LocalDateTime.of(2030, 2, 3, 8, 30));
        assertThat(editada.barricaId()).isEqualTo(b);
        assertThat(editada.observaciones()).isEqualTo("Con agua caliente");
        assertThat(editada.vinoId()).isNull();
        assertThat(editada.litros()).isNull();
    }

    @Test
    void siYaNoEstaPendiente_da409SinCambiarla() {
        var a = barrica("Editar C");
        var tarea = tareaService.crear(peticion(TipoTarea.VACIADO, FECHA, a, null, null));
        tareaService.cancelar(tarea.id());

        assertThatThrownBy(() -> tareaService.actualizar(tarea.id(), peticion(TipoTarea.VACIADO, FECHA.plusDays(1), a, null, null)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Solo se pueden editar tareas pendientes");
        assertThat(tareaService.findById(tarea.id()).fechaProgramada()).isEqualTo(FECHA);
    }

    @Test
    void compruebaLoMismoQueAlCrear() {
        var a = barrica("Editar D");
        var tarea = tareaService.crear(peticion(TipoTarea.VACIADO, FECHA, a, null, null));

        assertThatThrownBy(() -> tareaService.actualizar(tarea.id(), peticion(TipoTarea.VACIADO, FECHA, 999999L, null, null)))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> tareaService.actualizar(999999L, peticion(TipoTarea.VACIADO, FECHA, a, null, null)))
                .isInstanceOf(EntityNotFoundException.class).hasMessageContaining("Tarea no encontrada");
    }

    @Test
    void deUnaRegla_cambiaSoloLaTarea() {
        var a = barrica("Editar E");
        var regla = tareaService.crearRecurrente(new RecurrenciaRequest(
                peticion(TipoTarea.LIMPIADO, FECHA, a, null, null), 1, UnidadRecurrencia.SEMANAS, null));
        var tarea = tareaService.findByEstado(EstadoTarea.PENDIENTE).stream()
                .filter(t -> regla.id().equals(t.recurrenteId())).findFirst().orElseThrow();

        var editada = tareaService.actualizar(tarea.id(), peticion(TipoTarea.LIMPIADO, FECHA.plusDays(2), a, null, null));

        assertThat(editada.recurrenteId()).isEqualTo(regla.id());
        assertThat(tareaService.recurrentes()).filteredOn(r -> r.id().equals(regla.id())).first()
                .satisfies(r -> assertThat(r.proxima()).isEqualTo(FECHA.plusWeeks(1)));
    }

    private static TareaRequest peticion(TipoTarea tipo, LocalDateTime fecha, Long barrica, Long vino, BigDecimal litros) {
        return new TareaRequest(tipo, fecha, barrica, vino, litros, null, null, null, null, null, null, null);
    }

    private Long barrica(String nombre) {
        return barricaService.create(new BarricaRequest(nombre, new BigDecimal("225"), BigDecimal.ZERO, null, null, null,
                null, null, null, null, TipoRecipiente.BARRICA)).id();
    }

    private String token() throws Exception {
        return JsonPath.read(mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"admin\", \"password\": \"admin\"}"))
                .andReturn().getResponse().getContentAsString(), "$.token");
    }
}
