package com.molinero.bodega.lote.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Entity @Table(name = "lote") @Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Lote {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @NotBlank @Column(nullable = false, unique = true) private String codigo;
    @NotNull @Column(nullable = false) private Integer anoCosecha;
    private String vinedo;
    private String variedad;
    private String observaciones;
    @Column(name = "codigo_barras", unique = true) private String codigoBarras;
}
