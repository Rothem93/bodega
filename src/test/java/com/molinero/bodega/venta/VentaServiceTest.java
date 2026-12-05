package com.molinero.bodega.venta;

import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.venta.application.VentaServiceImpl;
import com.molinero.bodega.venta.domain.Venta;
import com.molinero.bodega.venta.infrastructure.persistence.VentaRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VentaServiceTest {

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private BotellaService botellaService;

    @InjectMocks
    private VentaServiceImpl ventaService;

    @Test
    void create_decrementaStockYGuarda() {
        var request = new VentaRequest(1L, 10, new BigDecimal("25.50"), "Venta test");
        when(ventaRepository.save(any())).thenAnswer(inv -> {
            Venta v = inv.getArgument(0);
            v.setId(1L);
            return v;
        });

        var result = ventaService.create(request);

        verify(botellaService).decrementarCantidad(eq(1L), eq(10), any(OrigenMovimiento.class));
        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.cantidad()).isEqualTo(10);
        assertThat(result.fecha()).isNotNull();
    }

    @Test
    void delete_restauraStockYElimina() {
        var venta = new Venta();
        venta.setId(1L);
        venta.setBotellaId(5L);
        venta.setCantidad(10);
        venta.setPrecioUnitario(new BigDecimal("20.00"));
        when(ventaRepository.findById(1L)).thenReturn(Optional.of(venta));

        ventaService.delete(1L);

        verify(botellaService).incrementarCantidad(eq(5L), eq(10), any(OrigenMovimiento.class));
        verify(ventaRepository).delete(venta);
    }

    @Test
    void delete_inexistente_lanzaExcepcion() {
        when(ventaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ventaService.delete(99L))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
