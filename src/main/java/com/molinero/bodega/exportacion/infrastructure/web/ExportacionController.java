package com.molinero.bodega.exportacion.infrastructure.web;

import com.molinero.bodega.exportacion.ExportacionService;
import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.TipoStock;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/exportar")
@RequiredArgsConstructor
public class ExportacionController {

    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final ExportacionService exportacionService;

    @GetMapping("/existencias")
    public ResponseEntity<byte[]> existencias() {
        return fichero("existencias-" + LocalDate.now(), exportacionService.existencias());
    }

    @GetMapping("/movimientos")
    public ResponseEntity<byte[]> movimientos(
            @RequestParam(required = false) TipoStock tipo,
            @RequestParam(required = false) Long entidadId,
            @RequestParam(required = false) MotivoMovimiento motivo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return fichero(nombre("movimientos", desde, hasta), exportacionService.movimientos(tipo, entidadId, motivo, desde, hasta));
    }

    @GetMapping("/ventas")
    public ResponseEntity<byte[]> ventas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return fichero(nombre("ventas", desde, hasta), exportacionService.ventas(desde, hasta));
    }

    private static String nombre(String base, LocalDate desde, LocalDate hasta) {
        if (desde == null && hasta == null) return base + "-" + LocalDate.now();
        return base + "_" + (desde != null ? desde : "inicio") + "_" + (hasta != null ? hasta : LocalDate.now());
    }

    private static ResponseEntity<byte[]> fichero(String nombre, byte[] contenido) {
        return ResponseEntity.ok()
                .contentType(CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(nombre + ".csv").build().toString())
                .body(contenido);
    }
}
