package com.molinero.bodega.tarea;

import com.molinero.bodega.tarea.infrastructure.persistence.TareaRecurrenteRepository;
import com.molinero.bodega.accion.EmbotellarRequest;
import com.molinero.bodega.accion.EmbotellarService;
import com.molinero.bodega.barrica.BarricaResponse;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.operacion.OperacionService;
import com.molinero.bodega.barrica.TipoRecipiente;
import com.molinero.bodega.tarea.application.TareaServiceImpl;
import com.molinero.bodega.tarea.domain.TareaProgramada;
import com.molinero.bodega.tarea.infrastructure.persistence.TareaProgramadaRepository;
import com.molinero.bodega.vino.VinoService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionOperations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TareaServiceTest {

    @Mock private TareaProgramadaRepository tareaRepository;
    @Mock private BarricaService barricaService;
    @Mock private VinoService vinoService;
    @Mock private EmbotellarService embotellarService;
    @Mock private OperacionService operacionService;
    @Mock private TareaRecurrenteRepository recurrenteRepository;

    private TareaServiceImpl tareaService;

    @BeforeEach
    void setUp() {
        tareaService = new TareaServiceImpl(tareaRepository, barricaService, vinoService, embotellarService, operacionService,
                TransactionOperations.withoutTransaction(), recurrenteRepository);
    }

    private void reservaPermitida(Long id) {
        when(tareaRepository.cambiarEstado(id, EstadoTarea.PENDIENTE, EstadoTarea.EN_PROCESO)).thenReturn(1);
    }

    @Test
    void crear_creaTareaPendiente() {
        var request = new TareaRequest(TipoTarea.VACIADO, LocalDateTime.now().plusHours(1),
                1L, null, null, null, null, null, null, null, null, "Test vaciado");
        when(tareaRepository.save(any())).thenAnswer(inv -> {
            TareaProgramada t = inv.getArgument(0);
            t.setId(1L);
            return t;
        });

        var result = tareaService.crear(request);

        assertThat(result.estado()).isEqualTo(EstadoTarea.PENDIENTE);
        assertThat(result.tipo()).isEqualTo(TipoTarea.VACIADO);
    }

    @Test
    void crear_barricaInexistente_noGuardaLaTarea() {
        var request = new TareaRequest(TipoTarea.LIMPIADO, LocalDateTime.now().plusHours(1),
                99L, null, null, null, null, null, null, null, null, null);
        when(barricaService.findById(99L)).thenThrow(new EntityNotFoundException("Barrica no encontrada: 99"));

        assertThatThrownBy(() -> tareaService.crear(request))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("99");
        verify(tareaRepository, never()).save(any());
    }

    @Test
    void crear_embotellado_compruebaBarricaYVino() {
        var request = new TareaRequest(TipoTarea.EMBOTELLADO, LocalDateTime.now().plusHours(1),
                3L, 5L, null, 12, null, 1L, 1L, 1L, 2L, null);
        when(tareaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = tareaService.crear(request);

        verify(barricaService).findById(3L);
        verify(vinoService).findById(5L);
        assertThat(result.barricaId()).isEqualTo(3L);
    }

    @Test
    void crear_llenadoConVinoInexistente_noGuardaLaTarea() {
        var request = new TareaRequest(TipoTarea.LLENADO, LocalDateTime.now().plusHours(1),
                1L, 99L, null, null, null, null, null, null, null, null);
        when(vinoService.findById(99L)).thenThrow(new EntityNotFoundException("Vino no encontrado: 99"));

        assertThatThrownBy(() -> tareaService.crear(request)).isInstanceOf(EntityNotFoundException.class);
        verify(tareaRepository, never()).save(any());
    }

    @Test
    void cancelar_pendiente_cancela() {
        var tarea = new TareaProgramada();
        tarea.setId(1L);
        tarea.setEstado(EstadoTarea.PENDIENTE);
        when(tareaRepository.findById(1L)).thenReturn(Optional.of(tarea));
        when(tareaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = tareaService.cancelar(1L);

        assertThat(result.estado()).isEqualTo(EstadoTarea.CANCELADA);
    }

    @Test
    void cancelar_completada_lanzaExcepcion() {
        var tarea = new TareaProgramada();
        tarea.setId(1L);
        tarea.setEstado(EstadoTarea.COMPLETADA);
        when(tareaRepository.findById(1L)).thenReturn(Optional.of(tarea));

        assertThatThrownBy(() -> tareaService.cancelar(1L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("pendientes");
    }

    @Test
    void ejecutar_vaciado_vaciaBarrica() {
        reservaPermitida(1L);
        var tarea = new TareaProgramada();
        tarea.setId(1L);
        tarea.setTipo(TipoTarea.VACIADO);
        tarea.setEstado(EstadoTarea.PENDIENTE);
        tarea.setBarricaId(1L);
        when(tareaRepository.findById(1L)).thenReturn(Optional.of(tarea));
        when(tareaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = tareaService.ejecutar(1L);

        assertThat(result.estado()).isEqualTo(EstadoTarea.COMPLETADA);
        verify(barricaService).vaciar(1L, "Tarea #1");
    }

    @Test
    void ejecutar_llenado_llenaBarricaACapacidad() {
        reservaPermitida(1L);
        var tarea = new TareaProgramada();
        tarea.setId(1L);
        tarea.setTipo(TipoTarea.LLENADO);
        tarea.setEstado(EstadoTarea.PENDIENTE);
        tarea.setBarricaId(1L);
        tarea.setVinoId(5L);
        tarea.setLitros(null); // llena a capacidad

        when(tareaRepository.findById(1L)).thenReturn(Optional.of(tarea));
        when(tareaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(barricaService.findById(1L)).thenReturn(
                new BarricaResponse(1L, "Barrica", new BigDecimal("225"), BigDecimal.ZERO,
                        null, null, null, null, null, null, null, null, TipoRecipiente.BARRICA));

        var result = tareaService.ejecutar(1L);

        assertThat(result.estado()).isEqualTo(EstadoTarea.COMPLETADA);
        verify(barricaService).llenar(1L, new BigDecimal("225"), 5L, "Tarea #1");
    }

    @Test
    void ejecutar_llenado_cantidadExcesiva_marcaError() {
        reservaPermitida(1L);
        var tarea = new TareaProgramada();
        tarea.setId(1L);
        tarea.setTipo(TipoTarea.LLENADO);
        tarea.setEstado(EstadoTarea.PENDIENTE);
        tarea.setBarricaId(1L);
        tarea.setVinoId(5L);
        tarea.setLitros(new BigDecimal("500")); // excede capacidad

        when(tareaRepository.findById(1L)).thenReturn(Optional.of(tarea));
        when(tareaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(barricaService.findById(1L)).thenReturn(
                new BarricaResponse(1L, "Barrica", new BigDecimal("100"), BigDecimal.ZERO,
                        null, null, null, null, null, null, null, null, TipoRecipiente.BARRICA));
        // llenar throws when amount exceeds capacity
        org.mockito.Mockito.doThrow(new IllegalStateException("La cantidad a llenar (500) excede la capacidad de la barrica (100)"))
                .when(barricaService).llenar(1L, new BigDecimal("500"), 5L, "Tarea #1");

        var result = tareaService.ejecutar(1L);

        assertThat(result.estado()).isEqualTo(EstadoTarea.ERROR);
        assertThat(result.errorDetalle()).contains("excede la capacidad");
    }

    @Test
    void ejecutar_limpiado_limpiaBarrica() {
        reservaPermitida(1L);
        var tarea = new TareaProgramada();
        tarea.setId(1L);
        tarea.setTipo(TipoTarea.LIMPIADO);
        tarea.setEstado(EstadoTarea.PENDIENTE);
        tarea.setBarricaId(1L);

        when(tareaRepository.findById(1L)).thenReturn(Optional.of(tarea));
        when(tareaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = tareaService.ejecutar(1L);

        assertThat(result.estado()).isEqualTo(EstadoTarea.COMPLETADA);
        verify(barricaService).limpiar(1L, "Tarea #1");
    }

    @Test
    void ejecutar_barricaInexistente_marcaError() {
        reservaPermitida(1L);
        var tarea = new TareaProgramada();
        tarea.setId(1L);
        tarea.setTipo(TipoTarea.VACIADO);
        tarea.setEstado(EstadoTarea.PENDIENTE);
        tarea.setBarricaId(99L);

        when(tareaRepository.findById(1L)).thenReturn(Optional.of(tarea));
        when(tareaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        org.mockito.Mockito.doThrow(new EntityNotFoundException("Barrica no encontrada: 99"))
                .when(barricaService).vaciar(eq(99L), any());

        var result = tareaService.ejecutar(1L);

        assertThat(result.estado()).isEqualTo(EstadoTarea.ERROR);
        assertThat(result.errorDetalle()).contains("99");
    }

    @Test
    void ejecutar_tareaNoPendiente_lanzaExcepcionSinEjecutar() {
        var tarea = new TareaProgramada();
        tarea.setId(1L);
        tarea.setTipo(TipoTarea.VACIADO);
        tarea.setEstado(EstadoTarea.EN_PROCESO);
        when(tareaRepository.cambiarEstado(1L, EstadoTarea.PENDIENTE, EstadoTarea.EN_PROCESO)).thenReturn(0);
        when(tareaRepository.findById(1L)).thenReturn(Optional.of(tarea));

        assertThatThrownBy(() -> tareaService.ejecutar(1L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("EN_PROCESO");
        verifyNoInteractions(barricaService);
    }

    @Test
    void ejecutar_errorSinMensaje_guardaNombreDeLaExcepcion() {
        reservaPermitida(1L);
        var tarea = tareaPendiente(TipoTarea.VACIADO);
        when(tareaRepository.findById(1L)).thenReturn(Optional.of(tarea));
        when(tareaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new NullPointerException()).when(barricaService).vaciar(eq(1L), any());

        var result = tareaService.ejecutar(1L);

        assertThat(result.estado()).isEqualTo(EstadoTarea.ERROR);
        assertThat(result.errorDetalle()).isEqualTo("NullPointerException");
    }

    @Test
    void ejecutar_errorConMensajeLargo_loRecortaALaColumna() {
        reservaPermitida(1L);
        var tarea = tareaPendiente(TipoTarea.VACIADO);
        when(tareaRepository.findById(1L)).thenReturn(Optional.of(tarea));
        when(tareaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new IllegalStateException("x".repeat(400))).when(barricaService).vaciar(eq(1L), any());

        var result = tareaService.ejecutar(1L);

        assertThat(result.estado()).isEqualTo(EstadoTarea.ERROR);
        assertThat(result.errorDetalle()).hasSize(255);
    }

    @Test
    void ejecutar_embotelladoSinNumeroDeBotellas_marcaErrorSinEmbotellar() {
        reservaPermitida(1L);
        var tarea = tareaPendiente(TipoTarea.EMBOTELLADO);
        tarea.setCantidadBotellas(null);
        when(tareaRepository.findById(1L)).thenReturn(Optional.of(tarea));
        when(tareaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = tareaService.ejecutar(1L);

        assertThat(result.estado()).isEqualTo(EstadoTarea.ERROR);
        assertThat(result.errorDetalle()).contains("botellas");
        verifyNoInteractions(embotellarService);
    }

    @Test
    void ejecutar_embotellado_pasaBotellasYTamanoAlEmbotellado() {
        reservaPermitida(1L);
        var tarea = tareaPendiente(TipoTarea.EMBOTELLADO);
        tarea.setVinoId(5L);
        tarea.setCantidadBotellas(24);
        tarea.setLitrosPorBotella(new BigDecimal("0.375"));
        when(tareaRepository.findById(1L)).thenReturn(Optional.of(tarea));
        when(tareaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        tareaService.ejecutar(1L);

        var captor = ArgumentCaptor.forClass(EmbotellarRequest.class);
        verify(embotellarService).embotellar(captor.capture());
        assertThat(captor.getValue().barricaId()).isEqualTo(1L);
        assertThat(captor.getValue().cantidadBotellas()).isEqualTo(24);
        assertThat(captor.getValue().litrosPorBotellaOrDefault()).isEqualByComparingTo("0.375");
    }

    private TareaProgramada tareaPendiente(TipoTarea tipo) {
        var tarea = new TareaProgramada();
        tarea.setId(1L);
        tarea.setTipo(tipo);
        tarea.setEstado(EstadoTarea.PENDIENTE);
        tarea.setBarricaId(1L);
        return tarea;
    }
}
