package com.molinero.bodega.tarea.application;

import com.molinero.bodega.tarea.infrastructure.persistence.TareaProgramadaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Al arrancar, una tarea EN_PROCESO solo puede venir de una ejecución que se cortó (la aplicación se paró o cayó a
 * mitad). Como la operación y el paso a COMPLETADA van en la misma transacción, esa ejecución no dejó ningún cambio:
 * se pasa a ERROR para que aparezca en el panel y el usuario decida si la vuelve a programar. No se reintenta sola
 * porque la caída pudo deberse a la propia tarea.
 *
 * <p>Supone una única instancia de la aplicación (como el resto del diseño: usuario en memoria, planificador local).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TareasInterrumpidas {

    static final String MOTIVO = "Ejecución interrumpida: la aplicación se detuvo antes de terminar y no se aplicó "
            + "ningún cambio. Prográmala de nuevo si sigue siendo necesaria.";

    private final TareaProgramadaRepository repository;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public int marcarComoError() {
        int marcadas = repository.marcarInterrumpidas(MOTIVO);
        if (marcadas > 0) {
            log.warn("{} tarea(s) en EN_PROCESO al arrancar pasan a ERROR por ejecución interrumpida", marcadas);
        }
        return marcadas;
    }
}
