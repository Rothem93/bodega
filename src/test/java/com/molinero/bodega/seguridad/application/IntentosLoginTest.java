package com.molinero.bodega.seguridad.application;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IntentosLoginTest {

    /** Reloj que avanza a mano. */
    private static final class Reloj extends Clock {
        Instant ahora = Instant.parse("2026-12-06T10:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    private final Reloj reloj = new Reloj();
    private final IntentosLogin intentos = new IntentosLogin(reloj);

    @Test
    void cincoFallos_bloqueanQuinceMinutos_soloEsaParejaUsuarioIp() {
        for (int i = 0; i < IntentosLogin.MAXIMO; i++) intentos.fallo("Ana", "10.0.0.1");

        assertThatThrownBy(() -> intentos.comprobar("ana", "10.0.0.1"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Vuelve a intentarlo en 15 minutos");
        assertThatCode(() -> intentos.comprobar("ana", "10.0.0.2")).doesNotThrowAnyException();
        assertThatCode(() -> intentos.comprobar("luis", "10.0.0.1")).doesNotThrowAnyException();

        reloj.ahora = reloj.ahora.plus(Duration.ofMinutes(15));
        assertThatCode(() -> intentos.comprobar("ana", "10.0.0.1")).doesNotThrowAnyException();
    }

    @Test
    void unAcierto_borraLosFallos() {
        for (int i = 0; i < IntentosLogin.MAXIMO - 1; i++) intentos.fallo("ana", "ip");
        intentos.acierto("ana", "ip");
        intentos.fallo("ana", "ip");
        assertThatCode(() -> intentos.comprobar("ana", "ip")).doesNotThrowAnyException();
    }

    @Test
    void fallosMuySeparados_noSeAcumulan() {
        for (int i = 0; i < IntentosLogin.MAXIMO - 1; i++) intentos.fallo("ana", "ip");
        reloj.ahora = reloj.ahora.plus(Duration.ofHours(1));
        intentos.fallo("ana", "ip");
        assertThatCode(() -> intentos.comprobar("ana", "ip")).doesNotThrowAnyException();
    }
}
