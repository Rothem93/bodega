package com.molinero.bodega.seguridad.infrastructure.persistence;

import com.molinero.bodega.seguridad.Rol;
import com.molinero.bodega.seguridad.domain.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    long countByRolAndActivoTrue(Rol rol);

    List<Usuario> findAllByOrderByUsernameAsc();
}
