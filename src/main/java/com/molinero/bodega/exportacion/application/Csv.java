package com.molinero.bodega.exportacion.application;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Escritor de CSV para Excel en español (ver {@code ExportacionService}). */
final class Csv {

    private static final byte[] BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final StringBuilder texto = new StringBuilder();
    private final List<String> fila = new ArrayList<>();

    Csv(String... cabecera) {
        for (var c : cabecera) texto(c);
        fin();
    }

    Csv texto(String valor) {
        if (valor == null || valor.isEmpty()) {
            fila.add("");
            return this;
        }
        var v = "=+-@\t\r".indexOf(valor.charAt(0)) >= 0 ? "'" + valor : valor;
        if (v.contains(";") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            v = "\"" + v.replace("\"", "\"\"") + "\"";
        }
        fila.add(v);
        return this;
    }

    Csv numero(BigDecimal valor) {
        fila.add(valor == null ? "" : formato().format(valor));
        return this;
    }

    Csv numero(Integer valor) {
        fila.add(valor == null ? "" : valor.toString());
        return this;
    }

    Csv numero(Long valor) {
        fila.add(valor == null ? "" : valor.toString());
        return this;
    }

    Csv fecha(LocalDate valor) {
        fila.add(valor == null ? "" : FECHA.format(valor));
        return this;
    }

    Csv fecha(LocalDateTime valor) {
        fila.add(valor == null ? "" : FECHA_HORA.format(valor));
        return this;
    }

    Csv siNo(boolean valor) {
        fila.add(valor ? "Sí" : "No");
        return this;
    }

    /** Cierra la fila actual (fin de línea CRLF, el de Excel). */
    Csv fin() {
        texto.append(String.join(";", fila)).append("\r\n");
        fila.clear();
        return this;
    }

    byte[] bytes() {
        var salida = new ByteArrayOutputStream();
        salida.writeBytes(BOM);
        salida.writeBytes(texto.toString().getBytes(StandardCharsets.UTF_8));
        return salida.toByteArray();
    }

    /** Coma decimal, sin separador de miles y sin ceros sobrantes (12,5 y no 12,500). */
    private static DecimalFormat formato() {
        var f = new DecimalFormat("0.######", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("es-ES")));
        f.setGroupingUsed(false);
        return f;
    }
}
