package com.molinero.bodega.seguridad.application;

import com.molinero.bodega.seguridad.*;
import com.molinero.bodega.seguridad.domain.Usuario;
import com.molinero.bodega.seguridad.infrastructure.persistence.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public List<UsuarioResponse> listar() {
        return repository.findAllByOrderByUsernameAsc().stream().map(UsuarioResponse::from).toList();
    }

    @Override
    public UsuarioResponse buscar(String username) {
        return UsuarioResponse.from(repository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado: " + username)));
    }

    @Override
    @Transactional
    public UsuarioResponse crear(NuevoUsuarioRequest request) {
        var username = request.username().strip();
        if (repository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalStateException("Ya existe el usuario '%s'".formatted(username));
        }
        return UsuarioResponse.from(repository.save(nuevo(username, request.nombre(), request.rol(), request.password())));
    }

    /** También lo usa {@code AdminInicial} para el primer administrador. */
    Usuario nuevo(String username, String nombre, Rol rol, String password) {
        var usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setNombre(limpiar(nombre));
        usuario.setRol(rol);
        usuario.setActivo(true);
        usuario.setPasswordHash(passwordEncoder.encode(password));
        var ahora = ahora();
        usuario.setCredencialesDesde(ahora);
        usuario.setFechaAlta(ahora);
        return usuario;
    }

    @Override
    @Transactional
    public UsuarioResponse actualizar(Long id, ActualizarUsuarioRequest request, String quien) {
        var usuario = entidad(id);
        boolean esAdminActivo = usuario.isActivo() && usuario.getRol() == Rol.ADMIN;
        boolean seguiraSiendolo = request.activo() && request.rol() == Rol.ADMIN;
        if (usuario.getUsername().equalsIgnoreCase(quien) && !seguiraSiendolo && esAdminActivo) {
            throw new IllegalStateException("No puedes desactivarte ni quitarte el rol de administrador a ti mismo");
        }
        if (esAdminActivo && !seguiraSiendolo && repository.countByRolAndActivoTrue(Rol.ADMIN) <= 1) {
            throw new IllegalStateException("Tiene que quedar al menos un administrador activo");
        }
        usuario.setNombre(limpiar(request.nombre()));
        usuario.setRol(request.rol());
        usuario.setActivo(request.activo());
        return UsuarioResponse.from(repository.save(usuario));
    }

    @Override
    @Transactional
    public void restablecerPassword(Long id, String password) {
        ponerPassword(entidad(id), password);
    }

    @Override
    @Transactional
    public void cambiarPassword(String username, CambioPasswordRequest request) {
        var usuario = repository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado: " + username));
        if (!passwordEncoder.matches(request.actual(), usuario.getPasswordHash())) {
            throw new IllegalStateException("La contraseña actual no es correcta");
        }
        ponerPassword(usuario, request.nueva());
    }

    private void ponerPassword(Usuario usuario, String password) {
        usuario.setPasswordHash(passwordEncoder.encode(password));
        usuario.setCredencialesDesde(ahora());
        repository.save(usuario);
    }

    private Usuario entidad(Long id) {
        return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado: " + id));
    }

    /** Al milisegundo, la precisión con la que el token guarda cuándo se emitió ({@code emitidoMs}). */
    private static LocalDateTime ahora() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
