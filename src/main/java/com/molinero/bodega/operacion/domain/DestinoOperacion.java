package com.molinero.bodega.operacion.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class DestinoOperacion {

    @Column(name = "barrica_id", nullable = false)
    private Long barricaId;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal litros;
}
