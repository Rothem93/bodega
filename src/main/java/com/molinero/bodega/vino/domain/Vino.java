package com.molinero.bodega.vino.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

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
    /** Meses de crianza objetivo en recipiente; el panel avisa al cumplirlos. */
    @Column(name = "meses_crianza") private Integer mesesCrianza;
    /** Vino de coupage: litros de cada vino de origen (clave: su id). Vacío en un vino que no es mezcla. */
    @ElementCollection
    @CollectionTable(name = "vino_composicion", joinColumns = @JoinColumn(name = "vino_id"))
    @MapKeyColumn(name = "vino_origen_id")
    @Column(name = "litros", nullable = false, precision = 12, scale = 3)
    private Map<Long, BigDecimal> composicion = new HashMap<>();
}
