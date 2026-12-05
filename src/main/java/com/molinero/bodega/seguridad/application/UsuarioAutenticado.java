package com.molinero.bodega.seguridad.application;

import com.molinero.bodega.seguridad.Rol;
import com.molinero.bodega.seguridad.domain.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/** El usuario de la base de datos tal como lo ve Spring Security: rol como autoridad ROLE_ADMIN / ROLE_OPERARIO. */
public record UsuarioAutenticado(String username, String passwordHash, Rol rol, boolean activo,
                                 LocalDateTime credencialesDesde) implements UserDetails {

    public static UsuarioAutenticado de(Usuario u) {
        return new UsuarioAutenticado(u.getUsername(), u.getPasswordHash(), u.getRol(), u.isActivo(), u.getCredencialesDesde());
    }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    @Override public String getPassword() { return passwordHash; }

    @Override public String getUsername() { return username; }

    @Override public boolean isEnabled() { return activo; }
}
