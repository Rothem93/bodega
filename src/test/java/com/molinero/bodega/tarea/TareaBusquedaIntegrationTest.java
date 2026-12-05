package com.molinero.bodega.tarea;

import com.molinero.bodega.tarea.domain.TareaProgramada;
import com.molinero.bodega.tarea.infrastructure.persistence.TareaProgramadaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class TareaBusquedaIntegrationTest {

    @Autowired private TareaService tareaService;
    @Autowired private TareaProgramadaRepository repository;

    private static final LocalDate DESDE = LocalDate.of(2021, 3, 1);
    private static final LocalDate HASTA = LocalDate.of(2021, 3, 31);

    @BeforeEach
    void datos() {
        guardar(TipoTarea.LLENADO, EstadoTarea.ERROR, LocalDateTime.of(2021, 3, 1, 0, 0));
        guardar(TipoTarea.VACIADO, EstadoTarea.ERROR, LocalDateTime.of(2021, 3, 15, 12, 0));
        guardar(TipoTarea.LLENADO, EstadoTarea.COMPLETADA, LocalDateTime.of(2021, 3, 31, 23, 59));
        guardar(TipoTarea.LLENADO, EstadoTarea.ERROR, LocalDateTime.of(2021, 4, 1, 0, 0)); // fuera del rango
    }

    @Test
    void porRangoDeDias_incluyeLosDosExtremos() {
        var pagina = tareaService.buscar(null, null, DESDE, HASTA, PageRequest.of(0, 10));

        assertThat(pagina.getTotalElements()).isEqualTo(3);
    }

    @Test
    void combinaEstadoTipoYFechas() {
        var pagina = tareaService.buscar(EstadoTarea.ERROR, TipoTarea.LLENADO, DESDE, HASTA, PageRequest.of(0, 10));

        assertThat(pagina.getContent()).singleElement()
                .satisfies(t -> assertThat(t.fechaProgramada()).isEqualTo(LocalDateTime.of(2021, 3, 1, 0, 0)));
    }

    @Test
    void paginaYOrdena() {
        var pagina = tareaService.buscar(null, TipoTarea.LLENADO, DESDE, null,
                PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "fechaProgramada")));

        assertThat(pagina.getTotalElements()).isEqualTo(3);
        assertThat(pagina.getContent()).extracting(TareaResponse::fechaProgramada)
                .containsExactly(LocalDateTime.of(2021, 4, 1, 0, 0), LocalDateTime.of(2021, 3, 31, 23, 59));
    }

    private void guardar(TipoTarea tipo, EstadoTarea estado, LocalDateTime fecha) {
        var tarea = new TareaProgramada();
        tarea.setTipo(tipo);
        tarea.setEstado(estado);
        tarea.setFechaProgramada(fecha);
        tarea.setBarricaId(1L);
        repository.save(tarea);
    }
}
