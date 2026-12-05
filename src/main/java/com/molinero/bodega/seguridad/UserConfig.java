package com.molinero.bodega.seguridad;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Los usuarios están en la base de datos ({@code UsuarioDetailsService}); aquí solo el codificador de contraseñas. */
@Configuration
@EnableConfigurationProperties({JwtProperties.class, AdminProperties.class})
public class UserConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
