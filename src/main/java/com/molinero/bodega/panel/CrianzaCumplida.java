package com.molinero.bodega.panel;

import java.time.LocalDate;

/** Recipiente cuyo vino ha cumplido (o pasado) los meses de crianza objetivo desde que se llenó. */
public record CrianzaCumplida(Long barricaId, String barricaNombre, Long vinoId, String vinoNombre, LocalDate fechaLlenado,
                              int mesesCrianza, LocalDate cumplida) {
}
