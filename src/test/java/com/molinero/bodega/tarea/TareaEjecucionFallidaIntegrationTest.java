package com.molinero.bodega.tarea;

import com.molinero.bodega.barrica.domain.Barrica;
import com.molinero.bodega.barrica.infrastructure.persistence.BarricaRepository;
import com.molinero.bodega.botella.infrastructure.persistence.BotellaRepository;
import com.molinero.bodega.canula.domain.Canula;
import com.molinero.bodega.canula.infrastructure.persistence.CanulaRepository;
import com.molinero.bodega.corcho.domain.Corcho;
import com.molinero.bodega.corcho.infrastructure.persistence.CorchoRepository;
import com.molinero.bodega.etiqueta.PosicionEtiqueta;
import com.molinero.bodega.etiqueta.domain.Etiqueta;
import com.molinero.bodega.etiqueta.infrastructure.persistence.EtiquetaRepository;
import com.molinero.bodega.tarea.application.TareaScheduler;
import com.molinero.bodega.tarea.infrastructure.persistence.TareaProgramadaRepository;
import com.molinero.bodega.vino.domain.Vino;
import com.molinero.bodega.vino.infrastructure.persistence.VinoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pruebas de ejecución de tareas que fallan. La clase no es {@code @Transactional} a propósito:
 * el fallo que se cubre solo aparece cuando cada paso de la ejecución abre su propia transacción,
 * como ocurre al llamar desde el controlador o desde el planificador.
 */
@SpringBootTest(properties = "bodega.scheduler.intervalo-ms=3600000")
class TareaEjecucionFallidaIntegrationTest {

    @Autowired private TareaService tareaService;
    @Autowired private TareaScheduler tareaScheduler;
    @Autowired private TareaProgramadaRepository tareaRepository;
    @Autowired private BarricaRepository barricaRepository;
    @Autowired private VinoRepository vinoRepository;
    @Autowired private CorchoRepository corchoRepository;
    @Autowired private CanulaRepository canulaRepository;
    @Autowired private EtiquetaRepository etiquetaRepository;
    @Autowired private BotellaRepository botellaRepository;

    @AfterEach
    void limpiar() {
        tareaRepository.deleteAll();
        botellaRepository.deleteAll();
        vinoRepository.deleteAll();
        barricaRepository.deleteAll();
        corchoRepository.deleteAll();
        canulaRepository.deleteAll();
        etiquetaRepository.deleteAll();
    }

    @Test
    void ejecutar_embotelladoSinStockDeCorcho_marcaErrorYNoTocaLaBarrica() {
        var datos = prepararEmbotellado(5);

        var tarea = tareaService.crear(tareaEmbotellado(datos, 10));
        var resultado = tareaService.ejecutar(tarea.id());

        assertThat(resultado.estado()).isEqualTo(EstadoTarea.ERROR);
        assertThat(resultado.errorDetalle()).contains("corcho");

        var guardada = tareaRepository.findById(tarea.id()).orElseThrow();
        assertThat(guardada.getEstado()).isEqualTo(EstadoTarea.ERROR);
        assertThat(guardada.getErrorDetalle()).contains("corcho");

        // La barrica se descuenta antes que el corcho: el fallo debe deshacer ese descuento.
        var barrica = barricaRepository.findById(datos.barricaId()).orElseThrow();
        assertThat(barrica.getCantidad()).isEqualByComparingTo("100");
        assertThat(botellaRepository.count()).isZero();
    }

    @Test
    void ejecutar_tareaYaEjecutada_noSeRepite() {
        var barrica = guardarBarrica("Barrica a vaciar", "100");
        var tarea = tareaService.crear(tareaVaciado(barrica.getId(), LocalDateTime.now().minusMinutes(1)));

        tareaService.ejecutar(tarea.id());

        var guardada = tareaRepository.findById(tarea.id()).orElseThrow();
        assertThat(guardada.getEstado()).isEqualTo(EstadoTarea.COMPLETADA);
        assertThatThrownBy(() -> tareaService.ejecutar(tarea.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("COMPLETADA");
    }

    @Test
    void planificador_tareaQueFalla_noBloqueaLasSiguientes() {
        var datos = prepararEmbotellado(5);
        var otraBarrica = guardarBarrica("Barrica a vaciar", "80");

        var fallida = tareaService.crear(tareaEmbotellado(datos, 10));
        var siguiente = tareaService.crear(tareaVaciado(otraBarrica.getId(), LocalDateTime.now().minusMinutes(1)));

        tareaScheduler.ejecutarTareasPendientes();

        assertThat(tareaRepository.findById(fallida.id()).orElseThrow().getEstado())
                .isEqualTo(EstadoTarea.ERROR);
        assertThat(tareaRepository.findById(siguiente.id()).orElseThrow().getEstado())
                .isEqualTo(EstadoTarea.COMPLETADA);
        assertThat(barricaRepository.findById(otraBarrica.getId()).orElseThrow().getCantidad())
                .isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(tareaService.findPendientesParaEjecutar()).isEmpty();
    }

    private record DatosEmbotellado(Long barricaId, Long vinoId, Long corchoId, Long canulaId,
                                    Long etiquetaDelanteraId, Long etiquetaTraseraId) {
    }

    private DatosEmbotellado prepararEmbotellado(int stockCorchos) {
        var barrica = guardarBarrica("Barrica de embotellado", "100");

        var vino = new Vino();
        vino.setNombre("Tempranillo");
        vino.setCoste(new BigDecimal("100"));
        vino = vinoRepository.save(vino);
        barrica.setVinoId(vino.getId());
        barrica = barricaRepository.save(barrica);

        var corcho = new Corcho();
        corcho.setNombre("Corcho natural");
        corcho.setCantidad(stockCorchos);
        corcho = corchoRepository.save(corcho);

        var canula = new Canula();
        canula.setNombre("Cánula");
        canula.setCantidad(200);
        canula = canulaRepository.save(canula);

        var delantera = guardarEtiqueta("Etiqueta delantera", PosicionEtiqueta.DELANTERA);
        var trasera = guardarEtiqueta("Etiqueta trasera", PosicionEtiqueta.TRASERA);

        return new DatosEmbotellado(barrica.getId(), vino.getId(), corcho.getId(), canula.getId(),
                delantera.getId(), trasera.getId());
    }

    private Barrica guardarBarrica(String nombre, String litros) {
        var barrica = new Barrica();
        barrica.setNombre(nombre);
        barrica.setCapacidad(new BigDecimal("225"));
        barrica.setCantidad(new BigDecimal(litros));
        return barricaRepository.save(barrica);
    }

    private Etiqueta guardarEtiqueta(String nombre, PosicionEtiqueta posicion) {
        var etiqueta = new Etiqueta();
        etiqueta.setNombre(nombre);
        etiqueta.setCantidad(200);
        etiqueta.setPosicion(posicion);
        return etiquetaRepository.save(etiqueta);
    }

    private TareaRequest tareaEmbotellado(DatosEmbotellado datos, int botellas) {
        return new TareaRequest(TipoTarea.EMBOTELLADO, LocalDateTime.now().minusMinutes(5),
                datos.barricaId(), datos.vinoId(), null, botellas, null, datos.corchoId(), datos.canulaId(),
                datos.etiquetaDelanteraId(), datos.etiquetaTraseraId(), null);
    }

    private TareaRequest tareaVaciado(Long barricaId, LocalDateTime fecha) {
        return new TareaRequest(TipoTarea.VACIADO, fecha,
                barricaId, null, null, null, null, null, null, null, null, null);
    }
}
