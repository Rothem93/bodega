package com.molinero.bodega.producto_enologico.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import com.molinero.bodega.producto_enologico.UnidadProducto;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "producto_enologico")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ProductoEnologico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String nombre;

    @NotNull
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidad;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UnidadProducto unidad = UnidadProducto.UNIDAD;

    private LocalDate fechaCaducidad;

    @Column(precision = 12, scale = 3)
    private BigDecimal umbralWarning;

    @Column(name = "tipo_producto_enologico_id")
    private Long tipoProductoEnologicoId;

    @Column(name = "codigo_barras", unique = true)
    private String codigoBarras;

    /** Bloqueo optimista: dos cambios a la vez sobre la misma ficha dan 409 en lugar de pisarse. */
    @Version private Long version;
}
