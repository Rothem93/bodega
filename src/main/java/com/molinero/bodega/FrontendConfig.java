package com.molinero.bodega;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Sirve el frontend Angular empaquetado en {@code classpath:/static/} (ver el {@code pom.xml}). Las rutas del SPA
 * ({@code /vinos}, {@code /tareas?estado=ERROR}...) no son ficheros: se responden con {@code index.html} para que
 * recargar la página o abrir un enlace funcione. No se reenvían {@code /api/**} (un endpoint inexistente debe dar
 * 404, no la página) ni las rutas con extensión (un {@code .js} que falta es un 404 de verdad).
 */
@Configuration
public class FrontendConfig implements WebMvcConfigurer {

    private static final Resource INDEX = new ClassPathResource("static/index.html");

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String ruta, Resource ubicacion) throws IOException {
                        var recurso = super.getResource(ruta, ubicacion);
                        if (recurso != null) {
                            return recurso;
                        }
                        return esRutaDelSpa(ruta) && INDEX.exists() ? INDEX : null;
                    }
                });
    }

    static boolean esRutaDelSpa(String ruta) {
        var ultimoTramo = ruta.substring(ruta.lastIndexOf('/') + 1);
        return !ruta.startsWith("api/") && !ruta.equals("api") && !ultimoTramo.contains(".");
    }
}
