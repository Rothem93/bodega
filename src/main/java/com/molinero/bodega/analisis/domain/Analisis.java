package com.molinero.bodega.analisis.domain;

import com.molinero.bodega.analisis.OrigenAnalisis;
import com.molinero.bodega.analisis.ParametroAnalisis;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

/** Análisis de un recipiente. El recipiente, el vino y la tarea son ids sueltos de otros módulos. */
@Entity
@Table(name = "analisis")
@Getter
@Setter
@NoArgsConstructor
public class Analisis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "barrica_id", nullable = false)
    private Long barricaId;

    @Column(name = "vino_id")
    private Long vinoId;

    @Column(nullable = false)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrigenAnalisis origen;

    private String laboratorio;

    @Column(name = "tarea_id")
    private Long tareaId;

    @Column(length = 500)
    private String observaciones;

    @Column(nullable = false, length = 100)
    private String usuario;

    @ElementCollection
    @CollectionTable(name = "analisis_valor", joinColumns = @JoinColumn(name = "analisis_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "parametro", length = 30)
    @Column(name = "valor", nullable = false, precision = 12, scale = 4)
    private Map<ParametroAnalisis, BigDecimal> valores = new EnumMap<>(ParametroAnalisis.class);
}
