package com.molinero.bodega.tarea.domain;

import com.molinero.bodega.tarea.EstadoTarea;
import com.molinero.bodega.tarea.TipoTarea;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "tarea_programada")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TareaProgramada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoTarea tipo;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoTarea estado;

    @NotNull
    @Column(nullable = false)
    private LocalDateTime fechaProgramada;

    private LocalDateTime fechaEjecucion;

    @Column(name = "barrica_id")
    private Long barricaId;

    @Column(name = "vino_id")
    private Long vinoId;

    /** TRASIEGO: recipiente al que va el vino de {@code barricaId}. */
    @Column(name = "barrica_destino_id")
    private Long barricaDestinoId;

    /**
     * LLENADO: litros a cargar en la barrica; si es nulo se llena hasta su capacidad. TRASIEGO: litros a pasar; si es
     * nulo, todo lo que tenga al ejecutarse. Misma escala que la barrica.
     */
    @Column(precision = 12, scale = 3)
    private BigDecimal litros;

    /** EMBOTELLADO: número de botellas. */
    @Column(name = "cantidad_botellas")
    private Integer cantidadBotellas;

    /**
     * EMBOTELLADO: litros por botella; si es nulo se usa el valor por defecto del embotellado (0,75 L).
     * Escala 3 porque la escala por defecto (2) redondearía 0,375 a 0,38.
     */
    @Column(name = "litros_por_botella", precision = 6, scale = 3)
    private BigDecimal litrosPorBotella;

    @Column(name = "corcho_id")
    private Long corchoId;

    @Column(name = "canula_id")
    private Long canulaId;

    @Column(name = "etiqueta_delantera_id")
    private Long etiquetaDelanteraId;

    @Column(name = "etiqueta_trasera_id")
    private Long etiquetaTraseraId;

    private String observaciones;

    private String errorDetalle;

    /** Regla recurrente que generó la tarea, o nula. */
    @Column(name = "recurrente_id")
    private Long recurrenteId;
}
