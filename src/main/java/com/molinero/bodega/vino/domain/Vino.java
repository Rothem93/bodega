package com.molinero.bodega.vino.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.math.BigDecimal;

@Entity @Table(name = "vino") @Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Vino {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @NotBlank @Column(nullable = false) private String nombre;
    private String descripcion;
    @NotNull @Column(nullable = false) private BigDecimal coste;
    @Column(name = "tipo_uva_id") private Long tipoUvaId;
    @Column(name = "tipo_vino_id") private Long tipoVinoId;
    @Column(name = "lote_id") private Long loteId;
    @Column(name = "codigo_barras", unique = true) private String codigoBarras;
}
