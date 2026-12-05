package com.molinero.bodega.tarea;

import com.molinero.bodega.barrica.domain.Barrica;
import com.molinero.bodega.barrica.infrastructure.persistence.BarricaRepository;
import com.molinero.bodega.canula.domain.Canula;
import com.molinero.bodega.canula.infrastructure.persistence.CanulaRepository;
import com.molinero.bodega.corcho.domain.Corcho;
import com.molinero.bodega.corcho.infrastructure.persistence.CorchoRepository;
import com.molinero.bodega.etiqueta.PosicionEtiqueta;
import com.molinero.bodega.etiqueta.domain.Etiqueta;
import com.molinero.bodega.etiqueta.infrastructure.persistence.EtiquetaRepository;
import com.molinero.bodega.vino.domain.Vino;
import com.molinero.bodega.vino.infrastructure.persistence.VinoRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class TareaIntegrationTest {

    @Autowired private TareaService tareaService;
    @Autowired private BarricaRepository barricaRepository;
    @Autowired private VinoRepository vinoRepository;
    @Autowired private CorchoRepository corchoRepository;
    @Autowired private CanulaRepository canulaRepository;
    @Autowired private EtiquetaRepository etiquetaRepository;
    @Autowired private EntityManager entityManager;

    @Test
    void programarYEjecutarVaciado() {
        var barrica = new Barrica();
        barrica.setNombre("Barrica Test");
        barrica.setCapacidad(new BigDecimal("225"));
        barrica.setCantidad(new BigDecimal("150"));
        barrica = barricaRepository.save(barrica);

        var request = new TareaRequest(TipoTarea.VACIADO, LocalDateTime.now().minusMinutes(1),
                barrica.getId(), null, null, null, null, null, null, null, null, "Vaciado programado");
        var tarea = tareaService.crear(request);

        assertThat(tarea.estado()).isEqualTo(EstadoTarea.PENDIENTE);

        // Ejecutar
        var resultado = tareaService.ejecutar(tarea.id());

        assertThat(resultado.estado()).isEqualTo(EstadoTarea.COMPLETADA);
        var barricaActualizada = barricaRepository.findById(barrica.getId()).orElseThrow();
        assertThat(barricaActualizada.getCantidad()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void programarYEjecutarLlenado() {
        var barrica = new Barrica();
        barrica.setNombre("Barrica Vacía");
        barrica.setCapacidad(new BigDecimal("225"));
        barrica.setCantidad(BigDecimal.ZERO);
        barrica = barricaRepository.save(barrica);
        var vino = vino("Garnacha");

        var request = new TareaRequest(TipoTarea.LLENADO, LocalDateTime.now().minusMinutes(1),
                barrica.getId(), vino.getId(), new BigDecimal("200"), null, null, null, null, null, null, null);
        var tarea = tareaService.crear(request);
        var resultado = tareaService.ejecutar(tarea.id());

        assertThat(resultado.estado()).isEqualTo(EstadoTarea.COMPLETADA);
        var barricaActualizada = barricaRepository.findById(barrica.getId()).orElseThrow();
        assertThat(barricaActualizada.getCantidad()).isEqualByComparingTo(new BigDecimal("200"));
        assertThat(barricaActualizada.getVinoId()).isEqualTo(vino.getId());
    }

    @Test
    void llenadoYVaciado_fijanYBorranElVinoDeLaBarrica() {
        var barrica = new Barrica();
        barrica.setNombre("Barrica rotación");
        barrica.setCapacidad(new BigDecimal("225"));
        barrica.setCantidad(BigDecimal.ZERO);
        barrica = barricaRepository.save(barrica);
        var vino = vino("Mencía");

        var llenado = tareaService.crear(new TareaRequest(TipoTarea.LLENADO, LocalDateTime.now().minusMinutes(2),
                barrica.getId(), vino.getId(), null, null, null, null, null, null, null, null));
        tareaService.ejecutar(llenado.id());
        assertThat(barricaRepository.findById(barrica.getId()).orElseThrow().getVinoId()).isEqualTo(vino.getId());

        var vaciado = tareaService.crear(new TareaRequest(TipoTarea.VACIADO, LocalDateTime.now().minusMinutes(1),
                barrica.getId(), null, null, null, null, null, null, null, null, null));
        tareaService.ejecutar(vaciado.id());
        var vacia = barricaRepository.findById(barrica.getId()).orElseThrow();
        assertThat(vacia.getVinoId()).isNull();
        assertThat(vacia.getCantidad()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void findPendientesParaEjecutar_soloRetornaVencidas() {
        var barrica = new Barrica();
        barrica.setNombre("Barrica");
        barrica.setCapacidad(new BigDecimal("100"));
        barrica.setCantidad(new BigDecimal("50"));
        barrica = barricaRepository.save(barrica);

        // Tarea ya vencida
        tareaService.crear(new TareaRequest(TipoTarea.VACIADO, LocalDateTime.now().minusHours(1),
                barrica.getId(), null, null, null, null, null, null, null, null, null));

        // Tarea futura
        tareaService.crear(new TareaRequest(TipoTarea.LLENADO, LocalDateTime.now().plusHours(1),
                barrica.getId(), vino("Bobal").getId(), null, null, null, null, null, null, null, null));

        var pendientes = tareaService.findPendientesParaEjecutar();
        assertThat(pendientes).hasSize(1);
        assertThat(pendientes.getFirst().tipo()).isEqualTo(TipoTarea.VACIADO);
    }

    @Test
    void programarYEjecutarEmbotellado_conBotellasDe375ml_descuentaLosLitrosCorrectos() {
        var barrica = new Barrica();
        barrica.setNombre("Barrica de embotellado");
        barrica.setCapacidad(new BigDecimal("225"));
        barrica.setCantidad(new BigDecimal("100"));
        barrica = barricaRepository.save(barrica);

        var vino = new Vino();
        vino.setNombre("Verdejo");
        vino.setCoste(new BigDecimal("100"));
        vino = vinoRepository.save(vino);
        barrica.setVinoId(vino.getId());

        var corcho = new Corcho();
        corcho.setNombre("Corcho");
        corcho.setCantidad(100);
        corcho = corchoRepository.save(corcho);

        var canula = new Canula();
        canula.setNombre("Cánula");
        canula.setCantidad(100);
        canula = canulaRepository.save(canula);

        var delantera = etiqueta("Delantera", PosicionEtiqueta.DELANTERA);
        var trasera = etiqueta("Trasera", PosicionEtiqueta.TRASERA);

        var tarea = tareaService.crear(new TareaRequest(TipoTarea.EMBOTELLADO, LocalDateTime.now().minusMinutes(1),
                barrica.getId(), vino.getId(), null, 24, new BigDecimal("0.375"), corcho.getId(), canula.getId(),
                delantera.getId(), trasera.getId(), null));
        var resultado = tareaService.ejecutar(tarea.id());

        assertThat(resultado.estado()).isEqualTo(EstadoTarea.COMPLETADA);
        assertThat(resultado.cantidadBotellas()).isEqualTo(24);
        assertThat(resultado.litrosPorBotella()).isEqualByComparingTo("0.375");
        // 24 botellas x 0,375 L = 9 L; con el tamaño fijo anterior (0,75 L) habrían sido 18 L.
        assertThat(barricaRepository.findById(barrica.getId()).orElseThrow().getCantidad())
                .isEqualByComparingTo("91");
        assertThat(corchoRepository.findById(corcho.getId()).orElseThrow().getCantidad()).isEqualTo(76);
    }

    @Test
    void programarYEjecutarLlenado_conMililitros_noRedondea() {
        var barrica = new Barrica();
        barrica.setNombre("Barrica vacía");
        barrica.setCapacidad(new BigDecimal("225"));
        barrica.setCantidad(BigDecimal.ZERO);
        barrica = barricaRepository.save(barrica);

        var tarea = tareaService.crear(new TareaRequest(TipoTarea.LLENADO, LocalDateTime.now().minusMinutes(1),
                barrica.getId(), vino("Monastrell").getId(), new BigDecimal("150.375"), null, null, null, null, null, null, null));
        tareaService.ejecutar(tarea.id());

        // Forzar la lectura desde la base de datos: en memoria el valor siempre es exacto.
        entityManager.flush();
        entityManager.clear();

        assertThat(barricaRepository.findById(barrica.getId()).orElseThrow().getCantidad())
                .isEqualByComparingTo("150.375");
    }

    private Vino vino(String nombre) {
        var vino = new Vino();
        vino.setNombre(nombre);
        vino.setCoste(new BigDecimal("100"));
        return vinoRepository.save(vino);
    }

    private Etiqueta etiqueta(String nombre, PosicionEtiqueta posicion) {
        var etiqueta = new Etiqueta();
        etiqueta.setNombre(nombre);
        etiqueta.setCantidad(100);
        etiqueta.setPosicion(posicion);
        return etiquetaRepository.save(etiqueta);
    }
}
