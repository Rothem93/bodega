package com.molinero.bodega.seguridad;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@Configuration
@EnableConfigurationProperties({JwtProperties.class, AdminProperties.class})
public class UserConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(AdminProperties admin, PasswordEncoder passwordEncoder) {
        var user = User.builder()
                .username(admin.username())
                .password(passwordEncoder.encode(admin.password()))
                .roles("ADMIN")
                .build();
        return new InMemoryUserDetailsManager(user);
    }
}
