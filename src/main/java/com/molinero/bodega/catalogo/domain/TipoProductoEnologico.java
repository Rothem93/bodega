package com.molinero.bodega.catalogo.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tipo_producto_enologico")
@NoArgsConstructor
public class TipoProductoEnologico extends TipoBase {
}
