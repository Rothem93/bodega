package com.molinero.bodega.seguridad;

import com.molinero.bodega.seguridad.application.IntentosLogin;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UsuarioService usuarioService;
    private final IntentosLogin intentos;

    /** 401 con credenciales malas o usuario desactivado (mismo mensaje); 429 tras demasiados fallos seguidos. */
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody AuthRequest request, HttpServletRequest http) {
        var ip = http.getRemoteAddr();
        intentos.comprobar(request.username(), ip);
        try {
            var autenticacion = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
            intentos.acierto(request.username(), ip);
            var userDetails = (UserDetails) autenticacion.getPrincipal();
            var usuario = usuarioService.buscar(userDetails.getUsername());
            return new AuthResponse(jwtService.generateToken(userDetails), usuario.username(), usuario.nombre(), usuario.rol());
        } catch (AuthenticationException e) {
            intentos.fallo(request.username(), ip);
            throw e;
        }
    }

    /** Quién soy: lo usa el frontend al arrancar con un token guardado. Exige token (ver SecurityConfig). */
    @GetMapping("/yo")
    public UsuarioResponse yo(@AuthenticationPrincipal UserDetails usuario) {
        return usuarioService.buscar(usuario.getUsername());
    }

    /** Cambia la propia contraseña; el token actual deja de valer y hay que volver a entrar. */
    @PostMapping("/cambiar-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarPassword(@AuthenticationPrincipal UserDetails usuario, @Valid @RequestBody CambioPasswordRequest request) {
        usuarioService.cambiarPassword(usuario.getUsername(), request);
    }
}
