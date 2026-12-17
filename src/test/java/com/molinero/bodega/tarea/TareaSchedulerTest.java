package com.molinero.bodega.tarea;

import com.molinero.bodega.tarea.application.TareaScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TareaSchedulerTest {

    @Mock private TareaService tareaService;

    @Test
    void ejecutarTareasPendientes_unaFallaInesperadamente_sigueConLasDemas() {
        var scheduler = new TareaScheduler(tareaService);
        when(tareaService.findPendientesParaEjecutar()).thenReturn(List.of(pendiente(1L), pendiente(2L)));
        when(tareaService.ejecutar(1L)).thenThrow(new IllegalStateException("ya en proceso"));

        scheduler.ejecutarTareasPendientes();

        verify(tareaService).ejecutar(2L);
    }

    private TareaResponse pendiente(Long id) {
        return new TareaResponse(id, TipoTarea.VACIADO, EstadoTarea.PENDIENTE, LocalDateTime.now().minusMinutes(1),
                null, 1L, null, null, null, null, null, null, null, null, null, null, null);
    }
}
