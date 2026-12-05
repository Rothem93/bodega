package com.molinero.bodega;

import com.jayway.jsonpath.JsonPath;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.domain.Barrica;
import com.molinero.bodega.barrica.infrastructure.persistence.BarricaRepository;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.botella.domain.Botella;
import com.molinero.bodega.botella.infrastructure.persistence.BotellaRepository;
import com.molinero.bodega.corcho.CorchoService;
import com.molinero.bodega.corcho.domain.Corcho;
import com.molinero.bodega.corcho.infrastructure.persistence.CorchoRepository;
import com.molinero.bodega.etiqueta.EtiquetaService;
import com.molinero.bodega.etiqueta.PosicionEtiqueta;
import com.molinero.bodega.etiqueta.domain.Etiqueta;
import com.molinero.bodega.etiqueta.infrastructure.persistence.EtiquetaRepository;
import com.molinero.bodega.tarea.EstadoTarea;
import com.molinero.bodega.tarea.TipoTarea;
import com.molinero.bodega.tarea.domain.TareaProgramada;
import com.molinero.bodega.tarea.infrastructure.persistence.TareaProgramadaRepository;
import com.molinero.bodega.venta.domain.Venta;
import com.molinero.bodega.venta.infrastructure.persistence.VentaRepository;
import com.molinero.bodega.vino.VinoService;
import com.molinero.bodega.vino.domain.Vino;
import com.molinero.bodega.vino.infrastructure.persistence.VinoRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Borrar una entidad que otro módulo usa da 409 con el detalle; sin usos, se borra. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BorradoConUsosIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private VinoService vinoService;
    @Autowired private BarricaService barricaService;
    @Autowired private CorchoService corchoService;
    @Autowired private EtiquetaService etiquetaService;
    @Autowired private BotellaService botellaService;
    @Autowired private VinoRepository vinoRepository;
    @Autowired private BarricaRepository barricaRepository;
    @Autowired private CorchoRepository corchoRepository;
    @Autowired private EtiquetaRepository etiquetaRepository;
    @Autowired private BotellaRepository botellaRepository;
    @Autowired private VentaRepository ventaRepository;
    @Autowired private TareaProgramadaRepository tareaRepository;

    @Test
    void vinoEnUnaBarrica_da409PorHttpConElDetalle() throws Exception {
        var vino = vino("Rioja");
        barrica("Barrica A", vino.getId());

        var respuesta = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "admin", "password": "admin"}
                                """))
                .andReturn().getResponse().getContentAsString();
        mockMvc.perform(delete("/api/vinos/" + vino.getId())
                        .header("Authorization", "Bearer " + JsonPath.read(respuesta, "$.token")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No se puede borrar el vino 'Rioja': está en uso (barricas: 1)"));

        assertThat(vinoRepository.existsById(vino.getId())).isTrue();
    }

    @Test
    void vinoConBotellasYTareaPendiente_enumeraTodosLosUsos() {
        var vino = vino("Garnacha");
        var botella = new Botella();
        botella.setCantidad(6);
        botella.setVinoId(vino.getId());
        botellaRepository.save(botella);
        var barrica = barrica("Barrica B", null);
        var llenado = tarea(TipoTarea.LLENADO, EstadoTarea.PENDIENTE, barrica.getId());
        llenado.setVinoId(vino.getId());

        assertThatThrownBy(() -> vinoService.delete(vino.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No se puede borrar el vino 'Garnacha': está en uso (botellas: 1, tareas pendientes: 1)");
    }

    @Test
    void barricaConTareaPendiente_noSeBorraHastaCancelarla() {
        var barrica = barrica("Barrica C", null);
        var limpieza = tarea(TipoTarea.LIMPIADO, EstadoTarea.PENDIENTE, barrica.getId());

        assertThatThrownBy(() -> barricaService.delete(barrica.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("la barrica 'Barrica C'")
                .hasMessageContaining("tareas pendientes: 1");

        // Las tareas ya cerradas son historial y no impiden borrar.
        limpieza.setEstado(EstadoTarea.CANCELADA);
        tarea(TipoTarea.VACIADO, EstadoTarea.COMPLETADA, barrica.getId());
        barricaService.delete(barrica.getId());
        assertThat(barricaRepository.existsById(barrica.getId())).isFalse();
    }

    @Test
    void materialesDeUnEmbotelladoPendiente_noSeBorran() {
        var corcho = new Corcho();
        corcho.setNombre("Corcho natural");
        corcho.setCantidad(100);
        corcho = corchoRepository.save(corcho);
        var trasera = new Etiqueta();
        trasera.setNombre("Trasera");
        trasera.setCantidad(100);
        trasera.setPosicion(PosicionEtiqueta.TRASERA);
        trasera = etiquetaRepository.save(trasera);
        var embotellado = tarea(TipoTarea.EMBOTELLADO, EstadoTarea.PENDIENTE, barrica("Barrica D", null).getId());
        embotellado.setCorchoId(corcho.getId());
        embotellado.setEtiquetaTraseraId(trasera.getId());

        var corchoId = corcho.getId();
        var traseraId = trasera.getId();
        assertThatThrownBy(() -> corchoService.delete(corchoId)).hasMessageContaining("el corcho 'Corcho natural'");
        assertThatThrownBy(() -> etiquetaService.delete(traseraId)).hasMessageContaining("la etiqueta 'Trasera'");
    }

    @Test
    void botellaConVentas_noSeBorra_yLibreSi() {
        var conVentas = new Botella();
        conVentas.setCantidad(10);
        var conVentasId = botellaRepository.save(conVentas).getId();
        var venta = new Venta();
        venta.setBotellaId(conVentasId);
        venta.setCantidad(2);
        venta.setPrecioUnitario(new BigDecimal("10"));
        venta.setFecha(LocalDateTime.now());
        ventaRepository.save(venta);

        assertThatThrownBy(() -> botellaService.delete(conVentasId))
                .hasMessage("No se puede borrar la botella '#%d': está en uso (ventas: 1)".formatted(conVentasId));

        var libre = new Botella();
        libre.setCantidad(10);
        var libreId = botellaRepository.save(libre).getId();
        botellaService.delete(libreId);
        assertThat(botellaRepository.existsById(libreId)).isFalse();
    }

    @Test
    void vinoSinUsos_seBorra() {
        var vino = vino("Sin usar");
        vinoService.delete(vino.getId());
        assertThat(vinoRepository.existsById(vino.getId())).isFalse();
    }

    private Vino vino(String nombre) {
        var v = new Vino();
        v.setNombre(nombre);
        v.setCoste(BigDecimal.ONE);
        return vinoRepository.save(v);
    }

    private Barrica barrica(String nombre, Long vinoId) {
        var b = new Barrica();
        b.setNombre(nombre);
        b.setCapacidad(new BigDecimal("225"));
        b.setCantidad(BigDecimal.ZERO);
        b.setVinoId(vinoId);
        return barricaRepository.save(b);
    }

    private TareaProgramada tarea(TipoTarea tipo, EstadoTarea estado, Long barricaId) {
        var t = new TareaProgramada();
        t.setTipo(tipo);
        t.setEstado(estado);
        t.setFechaProgramada(LocalDateTime.now().plusDays(30));
        t.setBarricaId(barricaId);
        return tareaRepository.save(t);
    }
}
