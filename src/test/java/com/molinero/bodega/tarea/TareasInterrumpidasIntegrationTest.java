package com.molinero.bodega.tarea;

import com.molinero.bodega.tarea.application.TareasInterrumpidas;
import com.molinero.bodega.tarea.domain.TareaProgramada;
import com.molinero.bodega.tarea.infrastructure.persistence.TareaProgramadaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "bodega.scheduler.intervalo-ms=3600000")
@Transactional
class TareasInterrumpidasIntegrationTest {

    @Autowired private TareasInterrumpidas tareasInterrumpidas;
    @Autowired private TareaProgramadaRepository repository;

    @Test
    void alArrancar_lasTareasEnProcesoPasanAErrorConElMotivo_yLasDemasNoCambian() {
        var interrumpida = guardar(EstadoTarea.EN_PROCESO);
        var pendiente = guardar(EstadoTarea.PENDIENTE);
        var completada = guardar(EstadoTarea.COMPLETADA);

        assertThat(tareasInterrumpidas.marcarComoError()).isEqualTo(1);

        var marcada = repository.findById(interrumpida.getId()).orElseThrow();
        assertThat(marcada.getEstado()).isEqualTo(EstadoTarea.ERROR);
        assertThat(marcada.getErrorDetalle()).startsWith("Ejecución interrumpida").hasSizeLessThanOrEqualTo(255);
        assertThat(repository.findById(pendiente.getId()).orElseThrow().getEstado()).isEqualTo(EstadoTarea.PENDIENTE);
        assertThat(repository.findById(completada.getId()).orElseThrow().getEstado()).isEqualTo(EstadoTarea.COMPLETADA);
    }

    private TareaProgramada guardar(EstadoTarea estado) {
        var t = new TareaProgramada();
        t.setTipo(TipoTarea.LIMPIADO);
        t.setEstado(estado);
        t.setFechaProgramada(LocalDateTime.now().plusDays(1));
        t.setBarricaId(1L);
        return repository.save(t);
    }
}
