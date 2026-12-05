package com.molinero.bodega.seguridad;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Usuario administrador en memoria. La contraseña llega por la variable de entorno {@code BODEGA_ADMIN_PASSWORD};
 * sin ella, o si está vacía, la aplicación no arranca.
 */
@Validated
@ConfigurationProperties("bodega.admin")
public record AdminProperties(
        @NotBlank @DefaultValue("admin") String username,
        @NotBlank String password
) {

    @Override
    public String toString() {
        return "AdminProperties[username=" + username + ", password=****]";
    }
}
