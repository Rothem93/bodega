package com.molinero.bodega.operacion;

import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.TipoRecipiente;
import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.MovimientoResponse;
import com.molinero.bodega.movimiento.MovimientoService;
import com.molinero.bodega.movimiento.TipoStock;
import com.molinero.bodega.producto_enologico.ProductoEnologicoRequest;
import com.molinero.bodega.producto_enologico.ProductoEnologicoService;
import com.molinero.bodega.producto_enologico.UnidadProducto;
import com.molinero.bodega.vino.VinoRequest;
import com.molinero.bodega.vino.VinoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class TratamientoIntegrationTest {

    @Autowired private OperacionService operacionService;
    @Autowired private BarricaService barricaService;
    @Autowired private VinoService vinoService;
    @Autowired private ProductoEnologicoService productoService;
    @Autowired private MovimientoService movimientoService;

    @Test
    void tresBarricasDe225A5GramosPorHectolitro_descuentan33_75Gramos() {
        var barricas = barricasLlenas("T", 3);
        var producto = producto("Metabisulfito T", "100", UnidadProducto.GRAMO, null);

        var operaciones = operacionService.tratar(new TratamientoRequest(barricas, producto, new BigDecimal("5"), "SO2"));

        assertThat(operaciones).hasSize(3).allSatisfy(o -> {
            assertThat(o.tipo()).isEqualTo(TipoOperacion.TRATAMIENTO);
            assertThat(o.cantidadProducto()).isEqualByComparingTo("11.25");
            assertThat(o.productoEnologicoId()).isEqualTo(producto);
        });
        assertThat(productoService.findById(producto).cantidad()).isEqualByComparingTo("66.25");
        var movimientos = movimientoService.buscar(TipoStock.PRODUCTO_ENOLOGICO, producto, MotivoMovimiento.TRATAMIENTO,
                null, null, PageRequest.of(0, 10)).getContent();
        assertThat(movimientos).hasSize(3).extracting(MovimientoResponse::referencia)
                .allMatch(r -> r.startsWith("Operación #"));
        // La ficha de la barrica lista el tratamiento.
        assertThat(operacionService.buscar(barricas.get(0), PageRequest.of(0, 10)).getContent())
                .extracting(OperacionResponse::tipo).containsExactly(TipoOperacion.TRATAMIENTO);
        // Y el producto, usado en tratamientos, ya no se borra.
        assertThatThrownBy(() -> productoService.delete(producto)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void productoEnKilos_laDosisVaEnGramosPorHectolitro() {
        var barricas = barricasLlenas("K", 1);
        var producto = producto("Bentonita K", "2", UnidadProducto.KILOGRAMO, null);

        operacionService.tratar(new TratamientoRequest(barricas, producto, new BigDecimal("40"), null));

        // 225 L × 40 g/hL = 90 g = 0,09 kg
        assertThat(productoService.findById(producto).cantidad()).isEqualByComparingTo("1.91");
    }

    @Test
    void caducadoSinStockOSinVino_dan409SinCambiarNada() {
        var barricas = barricasLlenas("C", 2);
        var caducado = producto("Caducado C", "100", UnidadProducto.GRAMO, LocalDate.now().minusDays(1));
        var escaso = producto("Escaso C", "10", UnidadProducto.GRAMO, null);
        var vacia = barricaService.create(new BarricaRequest("Vacía C", new BigDecimal("225"), BigDecimal.ZERO, null,
                null, null, null, null, null, null, TipoRecipiente.BARRICA)).id();

        assertThatThrownBy(() -> operacionService.tratar(new TratamientoRequest(barricas, caducado, BigDecimal.ONE, null)))
                .hasMessageContaining("caducó");
        assertThatThrownBy(() -> operacionService.tratar(new TratamientoRequest(barricas, escaso, new BigDecimal("5"), null)))
                .hasMessageContaining("necesita 22.5 g de 'Escaso C' y hay 10 g");
        assertThatThrownBy(() -> operacionService.tratar(new TratamientoRequest(List.of(vacia), escaso, BigDecimal.ONE, null)))
                .hasMessageContaining("no tiene vino");
        assertThat(productoService.findById(escaso).cantidad()).isEqualByComparingTo("10");
    }

    @Test
    void depositoSeTrata_tinaNo() {
        var vino = vinoService.create(new VinoRequest("Vino R", null, BigDecimal.TEN, null, null, null, null)).id();
        var deposito = llena("D-R", TipoRecipiente.DEPOSITO, vino);
        var tina = llena("T-R", TipoRecipiente.TINA, vino);
        var producto = producto("Metabisulfito R", "100", UnidadProducto.GRAMO, null);

        assertThatThrownBy(() -> operacionService.tratar(
                new TratamientoRequest(List.of(deposito, tina), producto, new BigDecimal("4"), null)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("'T-R' es una tina");
        assertThat(productoService.findById(producto).cantidad()).isEqualByComparingTo("100");

        operacionService.tratar(new TratamientoRequest(List.of(deposito), producto, new BigDecimal("4"), null));
        assertThat(productoService.findById(producto).cantidad()).isEqualByComparingTo("91");
    }

    @Test
    void elStockDeProductoAdmiteDecimalesConSuUnidad() {
        var producto = producto("Ácido tartárico D", "1.5", UnidadProducto.KILOGRAMO, null);
        var ficha = productoService.findById(producto);
        assertThat(ficha.unidad()).isEqualTo(UnidadProducto.KILOGRAMO);
        assertThat(ficha.cantidad()).isEqualByComparingTo("1.5");
        // Editar sin unidad conserva la de la ficha.
        productoService.update(producto, new ProductoEnologicoRequest("Ácido tartárico D", new BigDecimal("1.5"), null,
                new BigDecimal("0.25"), null, null));
        assertThat(productoService.findById(producto).unidad()).isEqualTo(UnidadProducto.KILOGRAMO);
    }

    private List<Long> barricasLlenas(String prefijo, int n) {
        var vino = vinoService.create(new VinoRequest("Vino " + prefijo, null, BigDecimal.TEN, null, null, null, null)).id();
        return java.util.stream.IntStream.rangeClosed(1, n).mapToObj(i -> {
            return llena(prefijo + i, TipoRecipiente.BARRICA, vino);
        }).toList();
    }

    private Long llena(String nombre, TipoRecipiente tipo, Long vino) {
        var id = barricaService.create(new BarricaRequest(nombre, new BigDecimal("225"), BigDecimal.ZERO, null,
                null, null, null, null, null, null, tipo)).id();
        barricaService.llenar(id, new BigDecimal("225"), vino, "Prueba");
        return id;
    }

    private Long producto(String nombre, String cantidad, UnidadProducto unidad, LocalDate caducidad) {
        return productoService.create(new ProductoEnologicoRequest(nombre, new BigDecimal(cantidad), caducidad, null, null,
                null, unidad)).id();
    }
}
