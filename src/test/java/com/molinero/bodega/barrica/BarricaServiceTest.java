package com.molinero.bodega.barrica;

import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.MovimientoService;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.movimiento.TipoStock;
import com.molinero.bodega.codigobarras.CodigoBarrasService;
import com.molinero.bodega.barrica.application.BarricaServiceImpl;
import com.molinero.bodega.barrica.domain.Barrica;
import com.molinero.bodega.barrica.infrastructure.persistence.BarricaRepository;
import com.molinero.bodega.vino.VinoResponse;
import com.molinero.bodega.vino.VinoService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BarricaServiceTest {

    private static final OrigenMovimiento ORIGEN = OrigenMovimiento.de(MotivoMovimiento.EMBOTELLADO);

    @Mock
    private BarricaRepository barricaRepository;

    @Mock
    private VinoService vinoService;

    @Mock
    private CodigoBarrasService codigos;

    @Mock
    private com.molinero.bodega.catalogo.CatalogoService catalogo;

    @Mock
    private MovimientoService movimientos;

    @InjectMocks
    private BarricaServiceImpl barricaService;

    @BeforeEach
    void codigosLibres() {
        // El registro de códigos devuelve el código normalizado; aquí, el mismo que llega.
        lenient().when(codigos.reservar(any(), any(), any())).thenAnswer(inv -> inv.getArgument(2));
        lenient().when(barricaRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void findById_existente_retornaBarrica() {
        var barrica = new Barrica();
        barrica.setId(1L);
        barrica.setNombre("Barrica Roble");
        when(barricaRepository.findById(1L)).thenReturn(Optional.of(barrica));

        var result = barricaService.findById(1L);

        assertThat(result.nombre()).isEqualTo("Barrica Roble");
    }

    @Test
    void findById_inexistente_lanzaExcepcion() {
        when(barricaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> barricaService.findById(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void decrementarCantidad_suficiente_decrementa() {
        var barrica = new Barrica();
        barrica.setId(1L);
        barrica.setNombre("Barrica Test");
        barrica.setCantidad(new BigDecimal("100.00"));
        when(barricaRepository.findById(1L)).thenReturn(Optional.of(barrica));

        barricaService.decrementarCantidad(1L, new BigDecimal("30.00"), ORIGEN);

        assertThat(barrica.getCantidad()).isEqualByComparingTo(new BigDecimal("70.00"));
        verify(barricaRepository).saveAndFlush(barrica);
        verify(movimientos).registrar(TipoStock.BARRICA, 1L, new BigDecimal("-30.00"), new BigDecimal("70.00"), ORIGEN);
    }

    @Test
    void decrementarCantidad_insuficiente_lanzaExcepcion() {
        var barrica = new Barrica();
        barrica.setId(1L);
        barrica.setNombre("Barrica Test");
        barrica.setCantidad(new BigDecimal("10.00"));
        when(barricaRepository.findById(1L)).thenReturn(Optional.of(barrica));

        assertThatThrownBy(() -> barricaService.decrementarCantidad(1L, new BigDecimal("50.00"), ORIGEN))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no tiene suficiente cantidad");
    }

    @Test
    void create_guardaBarrica() {
        var request = new BarricaRequest("Nueva", new BigDecimal("200"), new BigDecimal("0"),
                null, null, null, null, 1L, null, null);
        when(barricaRepository.save(any())).thenAnswer(inv -> {
            Barrica b = inv.getArgument(0);
            b.setId(1L);
            return b;
        });

        var result = barricaService.create(request);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.nombre()).isEqualTo("Nueva");
        verify(barricaRepository).save(any());
    }

    private Barrica barricaGuardada(String cantidad, Long vinoId) {
        var barrica = new Barrica();
        barrica.setId(1L);
        barrica.setNombre("B1");
        barrica.setCapacidad(new BigDecimal("225"));
        barrica.setCantidad(new BigDecimal(cantidad));
        barrica.setVinoId(vinoId);
        when(barricaRepository.findById(1L)).thenReturn(Optional.of(barrica));
        return barrica;
    }

    private void vinoExiste(Long id, String nombre) {
        when(vinoService.findById(id)).thenReturn(new VinoResponse(id, nombre, null, BigDecimal.ONE, null, null, null, null));
    }

    @Test
    void llenar_fijaElVino() {
        var barrica = barricaGuardada("0", null);
        vinoExiste(5L, "Garnacha");

        barricaService.llenar(1L, new BigDecimal("200"), 5L, null);

        assertThat(barrica.getVinoId()).isEqualTo(5L);
        assertThat(barrica.getCantidad()).isEqualByComparingTo("200");
    }

    @Test
    void llenar_conOtroVinoDentro_rechazaSinMezclar() {
        var barrica = barricaGuardada("50", 4L);
        vinoExiste(5L, "Garnacha");

        assertThatThrownBy(() -> barricaService.llenar(1L, new BigDecimal("200"), 5L, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("contiene otro vino");
        assertThat(barrica.getVinoId()).isEqualTo(4L);
        verify(barricaRepository, never()).saveAndFlush(any());
    }

    @Test
    void llenar_conElMismoVino_rellena() {
        var barrica = barricaGuardada("50", 5L);
        vinoExiste(5L, "Garnacha");

        barricaService.llenar(1L, new BigDecimal("225"), 5L, null);

        assertThat(barrica.getCantidad()).isEqualByComparingTo("225");
    }

    @Test
    void llenar_vinoInexistente_lanza404() {
        barricaGuardada("0", null);
        when(vinoService.findById(9L)).thenThrow(new EntityNotFoundException("Vino no encontrado: 9"));

        assertThatThrownBy(() -> barricaService.llenar(1L, new BigDecimal("10"), 9L, null))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void vaciarYLimpiar_quitanElVino() {
        var barrica = barricaGuardada("100", 5L);

        barricaService.vaciar(1L, null);
        assertThat(barrica.getVinoId()).isNull();

        barrica.setVinoId(5L);
        barricaService.limpiar(1L, null);
        assertThat(barrica.getVinoId()).isNull();
    }
}
