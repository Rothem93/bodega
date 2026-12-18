package com.molinero.bodega.tarea.application;

import com.molinero.bodega.tarea.TareaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class TareaScheduler {

    private final TareaService tareaService;

    @Scheduled(fixedDelayString = "${bodega.scheduler.intervalo-ms:60000}")
    public void ejecutarTareasPendientes() {
        try {
            tareaService.generarRecurrentes();
        } catch (RuntimeException e) {
            log.error("No se pudieron generar las tareas recurrentes", e);
        }
        var pendientes = tareaService.findPendientesParaEjecutar();
        if (!pendientes.isEmpty()) {
            log.info("Ejecutando {} tarea(s) pendiente(s)", pendientes.size());
        }
        for (var tarea : pendientes) {
            // Un fallo inesperado en una tarea no debe impedir que se ejecuten las demás de esta pasada.
            try {
                tareaService.ejecutar(tarea.id());
            } catch (RuntimeException e) {
                log.error("No se pudo ejecutar la tarea {}", tarea.id(), e);
            }
        }
    }
}
