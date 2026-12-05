package com.molinero.bodega.seguridad.domain;

import com.molinero.bodega.seguridad.Rol;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "usuario")
@Getter @Setter @NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(length = 100)
    private String nombre;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    @Column(nullable = false)
    private boolean activo = true;

    /** Los tokens emitidos antes de este instante no valen: se mueve al cambiar la contraseña. */
    @Column(name = "credenciales_desde", nullable = false)
    private LocalDateTime credencialesDesde;

    @Column(name = "fecha_alta", nullable = false)
    private LocalDateTime fechaAlta;

    @Version
    private Long version;
}
