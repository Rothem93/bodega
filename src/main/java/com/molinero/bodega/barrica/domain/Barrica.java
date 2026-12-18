package com.molinero.bodega.barrica.domain;

import com.molinero.bodega.barrica.Tostado;
import com.molinero.bodega.barrica.TipoRecipiente;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "barrica")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Barrica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String nombre;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_recipiente", nullable = false, length = 20)
    private TipoRecipiente tipoRecipiente = TipoRecipiente.BARRICA;

    // Litros con escala 3 (mililitros): con la escala por defecto (2), embotellar botellas de 375 ml redondeaba
    // la cantidad restante (99,625 L se guardaba como 99,63 L).
    @NotNull
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal capacidad;

    @NotNull
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidad;

    private LocalDateTime fechaLlenado;

    private LocalDateTime fechaVaciado;

    private BigDecimal graduacion;

    @Column(precision = 12, scale = 3)
    private BigDecimal umbralWarning;

    @Column(name = "tipo_barrica_id")
    private Long tipoBarricaId;

    /** Vino que contiene ahora la barrica; lo fija el llenado y lo borran el vaciado y la limpieza. */
    @Column(name = "vino_id")
    private Long vinoId;

    @Column(name = "codigo_barras", unique = true)
    private String codigoBarras;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Tostado tostado;

    @Column(name = "anio_barrica")
    private Integer anioBarrica;

    /** Llenados tras estar vacía (el primero cuenta): cuántos vinos ha criado la barrica. */
    @Column(nullable = false)
    private Integer usos = 0;

    @Column(length = 50)
    private String zona;

    @Column(length = 20)
    private String fila;

    @Column(length = 20)
    private String altura;

    /** Bloqueo optimista: dos cambios a la vez sobre la misma ficha dan 409 en lugar de pisarse. */
    @Version
    private Long version;
}
