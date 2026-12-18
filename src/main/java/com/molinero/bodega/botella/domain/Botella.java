package com.molinero.bodega.botella.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "botella")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Botella {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fechaEmbotellado;

    private LocalDate fechaParaVenta;

    @NotNull
    @Column(nullable = false)
    private Integer cantidad;

    @Column(name = "vino_id")
    private Long vinoId;

    /** Recipiente del que se embotelló (nulo en las dadas de alta a mano y en las anteriores a la V12). */
    @Column(name = "barrica_id")
    private Long barricaId;

    @Column(name = "tipo_uva_id")
    private Long tipoUvaId;

    @Column(name = "tipo_barrica_id")
    private Long tipoBarricaId;

    @Column(name = "tipo_corcho_id")
    private Long tipoCorchoId;

    @Column(name = "tipo_vino_id")
    private Long tipoVinoId;

    @Column(name = "tipo_canula_id")
    private Long tipoCanulaId;

    @Column(name = "etiqueta_delantera_id")
    private Long etiquetaDelanteraId;

    @Column(name = "etiqueta_trasera_id")
    private Long etiquetaTraseraId;

    @Column(name = "codigo_barras", unique = true)
    private String codigoBarras;

    /** Bloqueo optimista: dos cambios a la vez sobre la misma ficha dan 409 en lugar de pisarse. */
    @Version
    private Long version;
}
