package com.molinero.bodega.seguridad;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Configuración de los tokens JWT. El secreto llega por la variable de entorno {@code BODEGA_JWT_SECRET}; sin él,
 * o si es demasiado corto, la aplicación no arranca.
 *
 * @param secret       clave HMAC; al menos 32 caracteres (256 bits), lo mínimo que exige HS256
 * @param expirationMs duración del token en milisegundos
 */
@Validated
@ConfigurationProperties("bodega.jwt")
public record JwtProperties(
        @NotBlank @Size(min = 32, message = "debe tener al menos 32 caracteres") String secret,
        @Positive @DefaultValue("3600000") long expirationMs
) {

    @Override
    public String toString() {
        return "JwtProperties[secret=****, expirationMs=" + expirationMs + "]";
    }
}
