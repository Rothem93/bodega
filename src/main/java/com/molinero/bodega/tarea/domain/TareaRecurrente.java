package com.molinero.bodega.tarea.domain;

import com.molinero.bodega.tarea.TareaRequest;
import com.molinero.bodega.tarea.TipoTarea;
import com.molinero.bodega.tarea.UnidadRecurrencia;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Regla que genera tareas: la plantilla (los datos de la tarea) y cada cuánto se repite. */
@Entity
@Table(name = "tarea_recurrente")
@Getter
@Setter
@NoArgsConstructor
public class TareaRecurrente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoTarea tipo;

    @Column(name = "barrica_id", nullable = false)
    private Long barricaId;

    @Column(name = "vino_id")
    private Long vinoId;

    @Column(name = "barrica_destino_id")
    private Long barricaDestinoId;

    @Column(precision = 12, scale = 3)
    private BigDecimal litros;

    @Column(name = "cantidad_botellas")
    private Integer cantidadBotellas;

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

    @Column(name = "cada_n", nullable = false)
    private Integer cadaN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private UnidadRecurrencia unidad;

    @Column(nullable = false)
    private LocalDateTime proxima;

    private LocalDate hasta;

    @Column(nullable = false)
    private boolean activa = true;

    /** La plantilla como petición de tarea, con la fecha dada. */
    public TareaRequest peticion(LocalDateTime fecha) {
        return new TareaRequest(tipo, fecha, barricaId, vinoId, litros, cantidadBotellas, litrosPorBotella, corchoId,
                canulaId, etiquetaDelanteraId, etiquetaTraseraId, observaciones, barricaDestinoId);
    }

    /** La fecha siguiente a la dada según la cadencia de la regla. */
    public LocalDateTime siguiente(LocalDateTime fecha) {
        return switch (unidad) {
            case DIAS -> fecha.plusDays(cadaN);
            case SEMANAS -> fecha.plusWeeks(cadaN);
            case MESES -> fecha.plusMonths(cadaN);
        };
    }
}
