package com.molinero.bodega.operacion.domain;

import com.molinero.bodega.operacion.TipoOperacion;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Historial de operaciones de bodega: solo se insertan. Los recipientes y el vino son ids sueltos de otros módulos. */
@Entity
@Table(name = "operacion_bodega")
@Getter
@Setter
@NoArgsConstructor
public class OperacionBodega {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoOperacion tipo;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(nullable = false, length = 100)
    private String usuario;

    @Column(name = "barrica_origen_id")
    private Long barricaOrigenId;

    @Column(name = "vino_id")
    private Long vinoId;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal litros;

    @Column(name = "merma_litros", nullable = false, precision = 12, scale = 3)
    private BigDecimal mermaLitros;

    @Column(length = 500)
    private String observaciones;

    @Column(name = "tarea_id")
    private Long tareaId;

    @Column(name = "producto_enologico_id")
    private Long productoEnologicoId;

    @Column(name = "cantidad_producto", precision = 12, scale = 3)
    private BigDecimal cantidadProducto;

    @Column(precision = 12, scale = 3)
    private BigDecimal dosis;

    @ElementCollection
    @CollectionTable(name = "operacion_destino", joinColumns = @JoinColumn(name = "operacion_id"))
    @OrderColumn(name = "orden")
    private List<DestinoOperacion> destinos = new ArrayList<>();

    /** Recipientes de los que sale el vino en un coupage (en las demás operaciones, {@link #barricaOrigenId}). */
    @ElementCollection
    @CollectionTable(name = "operacion_origen", joinColumns = @JoinColumn(name = "operacion_id"))
    @OrderColumn(name = "orden")
    private List<DestinoOperacion> origenes = new ArrayList<>();
}
