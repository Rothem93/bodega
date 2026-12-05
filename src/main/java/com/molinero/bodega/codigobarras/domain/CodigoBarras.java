package com.molinero.bodega.codigobarras.domain;

import com.molinero.bodega.codigobarras.TipoCodigo;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Un código de barras y la entidad que lo lleva. Las restricciones únicas cubren también las carreras entre peticiones. */
@Entity
@Table(name = "codigo_barras", uniqueConstraints = @UniqueConstraint(columnNames = {"tipo", "entidad_id"}))
@Getter
@Setter
@NoArgsConstructor
public class CodigoBarras {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String codigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoCodigo tipo;

    @Column(name = "entidad_id", nullable = false)
    private Long entidadId;
}
