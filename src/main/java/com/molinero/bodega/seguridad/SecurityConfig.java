package com.molinero.bodega.seguridad;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.http.HttpStatus;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * @param consolaH2 la consola H2 solo queda abierta si está activada (en local); con el perfil {@code prod} está
     *                  desactivada y {@code /h2-console} exige token como cualquier otra ruta (401). H2 además solo
     *                  acepta conexiones locales mientras {@code spring.h2.console.settings.web-allow-others} sea false.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
            @Value("${spring.h2.console.enabled:false}") boolean consolaH2) throws Exception {
        if (consolaH2) {
            // La consola usa su propio inicio de sesión (usuario de la base de datos) y se pinta en frames.
            http.authorizeHttpRequests(auth -> auth.requestMatchers("/h2-console/**").permitAll())
                    .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin));
        }
        return http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        // 403 con ProblemDetail, como el resto de errores, para que el frontend muestre el motivo.
                        .accessDeniedHandler((request, response, e) -> {
                            response.setStatus(HttpStatus.FORBIDDEN.value());
                            response.setContentType("application/problem+json;charset=UTF-8");
                            response.getWriter().write(
                                    "{\"title\":\"Forbidden\",\"status\":403,\"detail\":\"No tienes permiso para esta acción: pídesela a un administrador\"}");
                        }))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers("/api/auth/**").authenticated()
                        // Página de error interna: sin esto, un 400/405 que Spring reenvía a /error acaba en 401.
                        .requestMatchers("/error").permitAll()
                        // Comprobación de vida para Docker y el proxy; el resto de Actuator no se expone por web.
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        .requestMatchers("/api/usuarios/**").hasRole("ADMIN")
                        // Consultar, cualquiera con sesión.
                        .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                        // Trabajo diario del operario (Rol.OPERARIO): embotellar, vender, entradas y ajustes de
                        // stock, crear, ejecutar o cancelar tareas, imprimir etiquetas de código (que asigna
                        // códigos), operaciones de bodega y registrar análisis.
                        .requestMatchers(HttpMethod.POST, "/api/acciones/embotellar", "/api/ventas",
                                "/api/movimientos/entrada", "/api/movimientos/ajuste",
                                "/api/tareas", "/api/tareas/*/ejecutar", "/api/tareas/*/cancelar", "/api/tareas/recurrentes",
                                "/api/tareas/recurrentes/*/activar", "/api/tareas/recurrentes/*/desactivar",
                                "/api/escaneo/etiquetas", "/api/operaciones/**", "/api/analisis")
                        .hasAnyRole("ADMIN", "OPERARIO")
                        // Todo lo demás que cambia datos (fichas, catálogo, borrados), solo el administrador.
                        .requestMatchers("/api/**").hasRole("ADMIN")
                        // Si la consola H2 está activa, su permitAll de arriba va antes y gana.
                        .requestMatchers("/h2-console/**").authenticated()
                        // El frontend empaquetado en el jar (index.html, JS, CSS y rutas del SPA): no lleva datos,
                        // la API sigue protegida por las reglas de arriba.
                        .requestMatchers(HttpMethod.GET, "/**").permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        var config = new CorsConfiguration();
        // ng serve, y la app híbrida (Capacitor): su WebView carga el frontend desde https://localhost en Android y
        // capacitor://localhost en iOS, y llama a la API con su URL completa (environment.movil.ts).
        config.setAllowedOrigins(List.of("http://localhost:4200", "https://localhost", "capacitor://localhost"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        // La app móvil lee el nombre del fichero de las exportaciones.
        config.setExposedHeaders(List.of("Content-Disposition"));
        config.setAllowCredentials(true);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

}
