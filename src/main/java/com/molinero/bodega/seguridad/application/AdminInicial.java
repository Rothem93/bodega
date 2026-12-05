package com.molinero.bodega.seguridad.application;

import com.molinero.bodega.seguridad.AdminProperties;
import com.molinero.bodega.seguridad.Rol;
import com.molinero.bodega.seguridad.infrastructure.persistence.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Con la tabla de usuarios vacía (primera vez) crea el administrador con {@code BODEGA_ADMIN_USERNAME} y
 * {@code BODEGA_ADMIN_PASSWORD}. Después esas variables ya no se usan: la contraseña se cambia desde la aplicación.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class AdminInicial {

    private final UsuarioRepository repository;
    private final UsuarioServiceImpl usuarios;
    private final AdminProperties admin;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void crearSiNoHayUsuarios() {
        if (repository.count() > 0) return;
        if (admin.password() == null || admin.password().isBlank()) {
            throw new IllegalStateException(
                    "No hay usuarios: define BODEGA_ADMIN_PASSWORD para crear el administrador inicial");
        }
        repository.save(usuarios.nuevo(admin.username(), "Administrador", Rol.ADMIN, admin.password()));
        log.info("Creado el administrador inicial '{}'", admin.username());
    }
}
