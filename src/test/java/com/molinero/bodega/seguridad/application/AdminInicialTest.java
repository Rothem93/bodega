package com.molinero.bodega.seguridad.application;

import com.molinero.bodega.seguridad.AdminProperties;
import com.molinero.bodega.seguridad.Rol;
import com.molinero.bodega.seguridad.domain.Usuario;
import com.molinero.bodega.seguridad.infrastructure.persistence.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AdminInicialTest {

    private final UsuarioRepository repository = mock(UsuarioRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final UsuarioServiceImpl usuarios = new UsuarioServiceImpl(repository, encoder);

    @Test
    void sinUsuarios_creaElAdministradorConLaContrasenaDeLasVariables() {
        when(repository.count()).thenReturn(0L);
        new AdminInicial(repository, usuarios, new AdminProperties("gestor", "clave-inicial")).crearSiNoHayUsuarios();

        var creado = ArgumentCaptor.forClass(Usuario.class);
        verify(repository).save(creado.capture());
        assertThat(creado.getValue().getUsername()).isEqualTo("gestor");
        assertThat(creado.getValue().getRol()).isEqualTo(Rol.ADMIN);
        assertThat(encoder.matches("clave-inicial", creado.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void sinUsuariosNiContrasena_noArranca() {
        when(repository.count()).thenReturn(0L);
        var inicial = new AdminInicial(repository, usuarios, new AdminProperties("admin", " "));

        assertThatThrownBy(inicial::crearSiNoHayUsuarios)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BODEGA_ADMIN_PASSWORD");
    }

    @Test
    void conUsuarios_noTocaNadaAunqueNoHayaContrasena() {
        when(repository.count()).thenReturn(3L);
        new AdminInicial(repository, usuarios, new AdminProperties("admin", null)).crearSiNoHayUsuarios();
        verify(repository, never()).save(any());
    }
}
