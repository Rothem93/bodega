package com.molinero.bodega.catalogo.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tipo_corcho")
@NoArgsConstructor
public class TipoCorcho extends TipoBase {
}
