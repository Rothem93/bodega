package com.molinero.bodega.tarea;

import com.molinero.bodega.analisis.AnalisisRequest;
import com.molinero.bodega.analisis.AnalisisService;
import com.molinero.bodega.analisis.OrigenAnalisis;
import com.molinero.bodega.analisis.ParametroAnalisis;
import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.TipoRecipiente;
import com.molinero.bodega.vino.VinoRequest;
import com.molinero.bodega.vino.VinoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class RecurrenciaIntegrationTest {

    @Autowired private TareaService tareaService;
    @Autowired private BarricaService barricaService;
    @Autowired private VinoService vinoService;
    @Autowired private AnalisisService analisisService;

    @Test
    void controlSemanal_alRegistrarElAnalisisGeneraElDeLaSemanaSiguiente() {
        var barrica = barricaLlena("RS");
        var primera = LocalDateTime.now().minusHours(1).truncatedTo(ChronoUnit.MINUTES);
        var regla = tareaService.crearRecurrente(new RecurrenciaRequest(control(barrica, primera), 1,
                UnidadRecurrencia.SEMANAS, null));

        var generadas = deRegla(regla.id());
        assertThat(generadas).singleElement().satisfies(t -> {
            assertThat(t.fechaProgramada()).isEqualTo(primera);
            assertThat(t.estado()).isEqualTo(EstadoTarea.PENDIENTE);
        });
        // Con una pendiente no se genera otra.
        tareaService.generarRecurrentes();
        assertThat(deRegla(regla.id())).hasSize(1);

        analisisService.crear(new AnalisisRequest(barrica, LocalDate.now(), OrigenAnalisis.INTERNO, null,
                generadas.get(0).id(), null, Map.of(ParametroAnalisis.PH, new BigDecimal("3.5"))));
        tareaService.generarRecurrentes();

        assertThat(deRegla(regla.id())).extracting(TareaResponse::fechaProgramada)
                .containsExactlyInAnyOrder(primera, primera.plusWeeks(1));
        assertThat(recurrente(regla.id()).proxima()).isEqualTo(primera.plusWeeks(2));
    }

    @Test
    void hechaConRetraso_laSiguienteVaEnLaPrimeraFechaQueNoHaPasado() {
        var barrica = barricaLlena("RR");
        var primera = LocalDateTime.now().minusDays(10).truncatedTo(ChronoUnit.MINUTES);
        var regla = tareaService.crearRecurrente(new RecurrenciaRequest(control(barrica, primera), 3,
                UnidadRecurrencia.DIAS, null));
        tareaService.cancelar(deRegla(regla.id()).get(0).id());

        tareaService.generarRecurrentes();

        // 10 días de retraso con cadencia de 3: la siguiente es la del día +12, dentro de 2 días.
        assertThat(deRegla(regla.id())).extracting(TareaResponse::fechaProgramada).contains(primera.plusDays(12));
    }

    @Test
    void alPasarLaFechaFinalODesactivada_noGeneraMas() {
        var barrica = barricaLlena("RH");
        var hoy = LocalDateTime.now().plusMinutes(5).truncatedTo(ChronoUnit.MINUTES);
        var conFin = tareaService.crearRecurrente(new RecurrenciaRequest(control(barrica, hoy), 1,
                UnidadRecurrencia.DIAS, hoy.toLocalDate()));
        var desactivada = tareaService.crearRecurrente(new RecurrenciaRequest(control(barrica, hoy), 1,
                UnidadRecurrencia.DIAS, null));
        tareaService.activarRecurrente(desactivada.id(), false);
        tareaService.cancelar(deRegla(conFin.id()).get(0).id());
        tareaService.cancelar(deRegla(desactivada.id()).get(0).id());

        tareaService.generarRecurrentes();

        assertThat(deRegla(conFin.id())).hasSize(1);
        assertThat(recurrente(conFin.id()).activa()).isFalse();
        assertThat(deRegla(desactivada.id())).hasSize(1);
        // Con una regla activa, el recipiente no se puede borrar.
        var otra = barricaLlena("RB");
        tareaService.crearRecurrente(new RecurrenciaRequest(control(otra, hoy.plusDays(1)), 1, UnidadRecurrencia.MESES, null));
        assertThatThrownBy(() -> barricaService.delete(otra)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void fechaFinalAnteriorALaPrimera_da409() {
        var barrica = barricaLlena("RF");
        var manana = LocalDateTime.now().plusDays(1);
        assertThatThrownBy(() -> tareaService.crearRecurrente(new RecurrenciaRequest(control(barrica, manana), 1,
                UnidadRecurrencia.DIAS, LocalDate.now()))).isInstanceOf(IllegalStateException.class);
    }

    private TareaRequest control(Long barrica, LocalDateTime fecha) {
        return new TareaRequest(TipoTarea.QUIMICOS_CONTROLES, fecha, barrica, null, null, null, null, null, null, null,
                null, "Control");
    }

    private List<TareaResponse> deRegla(Long regla) {
        return tareaService.buscar(null, null, null, null, PageRequest.of(0, 100)).getContent().stream()
                .filter(t -> regla.equals(t.recurrenteId())).toList();
    }

    private RecurrenciaResponse recurrente(Long id) {
        return tareaService.recurrentes().stream().filter(r -> r.id().equals(id)).findFirst().orElseThrow();
    }

    private Long barricaLlena(String nombre) {
        var vino = vinoService.create(new VinoRequest("Vino " + nombre, null, BigDecimal.TEN, null, null, null, null)).id();
        var id = barricaService.create(new BarricaRequest(nombre, new BigDecimal("225"), BigDecimal.ZERO, null, null, null,
                null, null, null, null, TipoRecipiente.BARRICA)).id();
        barricaService.llenar(id, new BigDecimal("225"), vino, "Prueba");
        return id;
    }
}
