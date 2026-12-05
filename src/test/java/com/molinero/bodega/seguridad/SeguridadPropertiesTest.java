package com.molinero.bodega.seguridad;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La aplicación no debe arrancar sin secreto JWT o con uno corto. La contraseña del administrador solo hace falta
 * en el primer arranque, con la tabla de usuarios vacía: lo comprueba {@code AdminInicial} (AdminInicialTest).
 */
class SeguridadPropertiesTest {

    private static final String SECRETO_VALIDO = "secreto-de-prueba-con-mas-de-32-caracteres";

    @Configuration
    @EnableConfigurationProperties({JwtProperties.class, AdminProperties.class})
    static class Propiedades {
    }

    private final ApplicationContextRunner contexto = new ApplicationContextRunner()
            .withUserConfiguration(Propiedades.class);

    @Test
    void conTodasLasCredenciales_arrancaYAplicaLaCaducidadPorDefecto() {
        contexto.withPropertyValues(
                        "bodega.jwt.secret=" + SECRETO_VALIDO,
                        "bodega.admin.username=gestor",
                        "bodega.admin.password=clave-local")
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    assertThat(ctx.getBean(JwtProperties.class).expirationMs()).isEqualTo(3_600_000L);
                    assertThat(ctx.getBean(AdminProperties.class).username()).isEqualTo("gestor");
                });
    }

    @Test
    void usuarioAdmin_porDefectoEsAdmin() {
        contexto.withPropertyValues("bodega.jwt.secret=" + SECRETO_VALIDO, "bodega.admin.password=clave-local")
                .run(ctx -> assertThat(ctx.getBean(AdminProperties.class).username()).isEqualTo("admin"));
    }

    @Test
    void sinSecretoJwt_noArranca() {
        contexto.withPropertyValues("bodega.admin.password=clave-local")
                .run(ctx -> assertThat(ctx).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("secret"));
    }

    @Test
    void secretoJwtCorto_noArranca() {
        contexto.withPropertyValues("bodega.jwt.secret=corto", "bodega.admin.password=clave-local")
                .run(ctx -> assertThat(ctx).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("secret"));
    }
}
