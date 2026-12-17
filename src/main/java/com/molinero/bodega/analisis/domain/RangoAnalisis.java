package com.molinero.bodega.analisis.domain;

import com.molinero.bodega.analisis.ParametroAnalisis;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "rango_analisis")
@Getter
@Setter
@NoArgsConstructor
public class RangoAnalisis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tipo_vino_id")
    private Long tipoVinoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ParametroAnalisis parametro;

    @Column(precision = 12, scale = 4)
    private BigDecimal minimo;

    @Column(precision = 12, scale = 4)
    private BigDecimal maximo;
}
