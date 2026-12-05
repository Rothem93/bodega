package com.molinero.bodega.seguridad;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Administrador inicial: solo se usa para crearlo cuando la tabla de usuarios está vacía (primer arranque). La
 * contraseña llega por {@code BODEGA_ADMIN_PASSWORD}; si falta en ese primer arranque, la aplicación no arranca.
 * Después se cambia desde la aplicación y estas variables ya no se leen.
 */
@Validated
@ConfigurationProperties("bodega.admin")
public record AdminProperties(
        @NotBlank @DefaultValue("admin") String username,
        String password
) {

    @Override
    public String toString() {
        return "AdminProperties[username=" + username + ", password=****]";
    }
}
