package com.molinero.bodega.seguridad.application;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Freno a la fuerza bruta: tras {@value #MAXIMO} fallos seguidos de un usuario desde una misma IP, el login queda
 * bloqueado {@link #BLOQUEO} para esa pareja (429). Un acierto borra la cuenta. En memoria: supone una sola instancia
 * y se reinicia al arrancar.
 */
@Component
public class IntentosLogin {

    static final int MAXIMO = 5;
    static final Duration BLOQUEO = Duration.ofMinutes(15);

    private record Fallos(int veces, Instant ultimo) {
    }

    private final Map<String, Fallos> fallos = new ConcurrentHashMap<>();
    private final Clock reloj;

    public IntentosLogin() {
        this(Clock.systemUTC());
    }

    IntentosLogin(Clock reloj) {
        this.reloj = reloj;
    }

    /** 429 si la pareja usuario-IP está bloqueada. */
    public void comprobar(String username, String ip) {
        var registro = fallos.get(clave(username, ip));
        if (registro == null || registro.veces() < MAXIMO) return;
        var fin = registro.ultimo().plus(BLOQUEO);
        var ahora = reloj.instant();
        if (ahora.isBefore(fin)) {
            long minutos = Math.max(1, (Duration.between(ahora, fin).toSeconds() + 59) / 60);  // hacia arriba
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos fallidos. Vuelve a intentarlo en %d minuto%s".formatted(minutos, minutos == 1 ? "" : "s"));
        }
        fallos.remove(clave(username, ip));
    }

    public void fallo(String username, String ip) {
        var ahora = reloj.instant();
        fallos.merge(clave(username, ip), new Fallos(1, ahora), (antes, nuevo) ->
                // Fallos muy separados en el tiempo no se acumulan.
                antes.ultimo().plus(BLOQUEO).isBefore(ahora) ? nuevo : new Fallos(antes.veces() + 1, ahora));
    }

    public void acierto(String username, String ip) {
        fallos.remove(clave(username, ip));
    }

    private static String clave(String username, String ip) {
        return (username == null ? "" : username.strip().toLowerCase()) + "|" + ip;
    }
}
