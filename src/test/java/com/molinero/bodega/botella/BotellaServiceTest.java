package com.molinero.bodega.botella;

import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.MovimientoService;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.movimiento.TipoStock;
import java.math.BigDecimal;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.botella.application.BotellaServiceImpl;
import com.molinero.bodega.botella.domain.Botella;
import com.molinero.bodega.botella.infrastructure.persistence.BotellaRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BotellaServiceTest {

    private static final OrigenMovimiento ORIGEN = OrigenMovimiento.de(MotivoMovimiento.VENTA_ANULADA);

    @Mock
    private BotellaRepository botellaRepository;

    @Mock
    private CodigoBarrasService codigos;

    @Mock
    private MovimientoService movimientos;

    @InjectMocks
    private BotellaServiceImpl botellaService;

    @BeforeEach
    void codigosLibres() {
        // El registro de códigos devuelve el código normalizado; aquí, el mismo que llega.
        lenient().when(codigos.reservar(any(), any(), any())).thenAnswer(inv -> inv.getArgument(2));
        lenient().when(botellaRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void create_sinCodigoDeBarras_generaUnoAPartirDelId() {
        when(botellaRepository.save(any())).thenAnswer(inv -> {
            Botella b = inv.getArgument(0);
            b.setId(42L);
            return b;
        });

        var result = botellaService.create(new BotellaRequest(null, null, 12, 1L, null, null, null, null, null,
                null, null, null));

        assertThat(result.codigoBarras()).isEqualTo("BOT-000042");
        verify(codigos).registrar(com.molinero.bodega.codigobarras.TipoCodigo.BOTELLA, 42L, "BOT-000042");
    }

    @Test
    void create_conCodigoDeBarras_loRespeta() {
        when(botellaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = botellaService.create(new BotellaRequest(null, null, 12, 1L, null, null, null, null, null,
                null, null, "EAN-8412345678901"));

        assertThat(result.codigoBarras()).isEqualTo("EAN-8412345678901");
    }

    @Test
    void update_sinCodigoDeBarras_conservaElAnterior() {
        var botella = new Botella();
        botella.setId(7L);
        botella.setCantidad(10);
        botella.setCodigoBarras("BOT-000007");
        when(botellaRepository.findById(7L)).thenReturn(Optional.of(botella));

        var result = botellaService.update(7L, new BotellaRequest(null, null, 8, 1L, null, null, null, null, null,
                null, null, null));

        assertThat(result.codigoBarras()).isEqualTo("BOT-000007");
        assertThat(result.cantidad()).isEqualTo(8);
    }

    @Test
    void decrementarCantidad_suficiente_decrementa() {
        var botella = new Botella();
        botella.setId(1L);
        botella.setCantidad(100);
        when(botellaRepository.findById(1L)).thenReturn(Optional.of(botella));

        botellaService.decrementarCantidad(1L, 30, ORIGEN);

        assertThat(botella.getCantidad()).isEqualTo(70);
    }

    @Test
    void decrementarCantidad_insuficiente_lanzaExcepcion() {
        var botella = new Botella();
        botella.setId(1L);
        botella.setCantidad(5);
        when(botellaRepository.findById(1L)).thenReturn(Optional.of(botella));

        assertThatThrownBy(() -> botellaService.decrementarCantidad(1L, 10, ORIGEN))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Stock insuficiente");
    }

    @Test
    void incrementarCantidad_incrementa() {
        var botella = new Botella();
        botella.setId(1L);
        botella.setCantidad(50);
        when(botellaRepository.findById(1L)).thenReturn(Optional.of(botella));

        botellaService.incrementarCantidad(1L, 20, ORIGEN);

        assertThat(botella.getCantidad()).isEqualTo(70);
        verify(botellaRepository).saveAndFlush(botella);
        verify(movimientos).registrar(TipoStock.BOTELLA, 1L, BigDecimal.valueOf(20), BigDecimal.valueOf(70), ORIGEN);
    }

    @Test
    void findById_inexistente_lanzaExcepcion() {
        when(botellaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> botellaService.findById(99L))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
