package com.molinero.bodega.catalogo.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tipo_vino")
@NoArgsConstructor
public class TipoVino extends TipoBase {
}
