package com.molinero.bodega.movimiento.domain;

import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.TipoStock;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Un cambio de stock. Solo se insertan: el historial no se edita ni se borra al borrar la entidad. */
@Entity
@Table(name = "movimiento_stock")
@Getter @Setter @NoArgsConstructor
public class MovimientoStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoStock tipo;

    @Column(name = "entidad_id", nullable = false)
    private Long entidadId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MotivoMovimiento motivo;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidad;

    @Column(name = "cantidad_resultante", nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidadResultante;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(length = 100)
    private String usuario;

    private String referencia;

    @Column(length = 500)
    private String observaciones;
}
