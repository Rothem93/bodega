package com.molinero.bodega.etiqueta.domain;

import com.molinero.bodega.etiqueta.PosicionEtiqueta;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Entity @Table(name = "etiqueta") @Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Etiqueta {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @NotBlank @Column(nullable = false) private String nombre;
    @NotNull @Column(nullable = false) private Integer cantidad;
    private Integer umbralWarning;
    @NotNull @Enumerated(EnumType.STRING) @Column(nullable = false) private PosicionEtiqueta posicion;
    @Column(name = "tipo_etiqueta_id") private Long tipoEtiquetaId;
    @Column(name = "codigo_barras", unique = true) private String codigoBarras;

    /** Bloqueo optimista: dos cambios a la vez sobre la misma ficha dan 409 en lugar de pisarse. */
    @Version private Long version;
}
