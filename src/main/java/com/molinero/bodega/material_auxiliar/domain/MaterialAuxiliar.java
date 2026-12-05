package com.molinero.bodega.material_auxiliar.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Entity
@Table(name = "material_auxiliar")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class MaterialAuxiliar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String nombre;

    @NotNull
    @Column(nullable = false)
    private Integer cantidad;

    private Integer umbralWarning;

    @Column(name = "tipo_material_auxiliar_id")
    private Long tipoMaterialAuxiliarId;

    @Column(name = "codigo_barras", unique = true)
    private String codigoBarras;

    /** Bloqueo optimista: dos cambios a la vez sobre la misma ficha dan 409 en lugar de pisarse. */
    @Version private Long version;
}
