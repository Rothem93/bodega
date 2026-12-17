package com.molinero.bodega.accion;

import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.accion.application.EmbotellarServiceImpl;
import com.molinero.bodega.barrica.BarricaResponse;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.barrica.TipoRecipiente;
import com.molinero.bodega.botella.BotellaRequest;
import com.molinero.bodega.botella.BotellaResponse;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.canula.CanulaResponse;
import com.molinero.bodega.canula.CanulaService;
import com.molinero.bodega.corcho.CorchoResponse;
import com.molinero.bodega.corcho.CorchoService;
import com.molinero.bodega.etiqueta.EtiquetaResponse;
import com.molinero.bodega.etiqueta.EtiquetaService;
import com.molinero.bodega.etiqueta.PosicionEtiqueta;
import com.molinero.bodega.vino.VinoResponse;
import com.molinero.bodega.vino.VinoService;
import org.springframework.data.domain.Page;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmbotellarServiceTest {

    @Mock private VinoService vinoService;
    @Mock private BarricaService barricaService;
    @Mock private CorchoService corchoService;
    @Mock private CanulaService canulaService;
    @Mock private EtiquetaService etiquetaService;
    @Mock private BotellaService botellaService;

    @InjectMocks
    private EmbotellarServiceImpl embotellarService;

    private void etiquetasCorrectas() {
        when(etiquetaService.findById(4L)).thenReturn(etiqueta(4L, "Delantera", PosicionEtiqueta.DELANTERA));
        when(etiquetaService.findById(7L)).thenReturn(etiqueta(7L, "Trasera", PosicionEtiqueta.TRASERA));
    }

    /** Barrica con 300 como tipo de barrica; {@code vinoId} es el vino que contiene ahora. */
    private static BarricaResponse barrica(Long id, Long vinoId, String cantidad) {
        return new BarricaResponse(id, "Barrica " + id, new BigDecimal("225"),
                cantidad == null ? null : new BigDecimal(cantidad), null, null, null, null, 300L, vinoId, null, null,
                TipoRecipiente.BARRICA);
    }

    private static EtiquetaResponse etiqueta(Long id, String nombre, PosicionEtiqueta posicion) {
        return new EtiquetaResponse(id, nombre, 200, null, posicion, null, null, null);
    }

    @Test
    void embotellar_decrementaTodosLosInsumosYCreaBotellas() {
        etiquetasCorrectas();
        when(vinoService.findById(1L)).thenReturn(
                new VinoResponse(1L, "Malbec", null, null, 5L, 6L, 8L, null));

        when(corchoService.findById(2L)).thenReturn(
                new CorchoResponse(2L, "Corcho Natural", 200, null, 100L, null, null));

        when(canulaService.findById(3L)).thenReturn(
                new CanulaResponse(3L, "Cánula Estándar", 200, null, 200L, null, null));

        when(barricaService.findById(10L)).thenReturn(
                barrica(10L, 1L, null));

        var botellaCreada = new BotellaResponse(1L, LocalDateTime.now(), null, 50,
                1L, 5L, 300L, 100L, 6L, 200L, 4L, 7L, null, null);
        when(botellaService.create(any(BotellaRequest.class), any(OrigenMovimiento.class))).thenReturn(botellaCreada);

        var request = new EmbotellarRequest(1L, 10L, 50, 2L, 3L, 4L, 7L, null);
        var result = embotellarService.embotellar(request);

        // 50 botellas * 0.75 litros = 37.5 litros
        verify(barricaService).decrementarCantidad(eq(10L), eq(new BigDecimal("37.50")), any(OrigenMovimiento.class));
        verify(corchoService).decrementarCantidad(eq(2L), eq(50), any(OrigenMovimiento.class));
        verify(canulaService).decrementarCantidad(eq(3L), eq(50), any(OrigenMovimiento.class));
        verify(etiquetaService).decrementarCantidad(eq(4L), eq(50), any(OrigenMovimiento.class));
        verify(etiquetaService).decrementarCantidad(eq(7L), eq(50), any(OrigenMovimiento.class));
        var botella = ArgumentCaptor.forClass(BotellaRequest.class);
        verify(botellaService).create(botella.capture(), any(OrigenMovimiento.class));
        // El tipo de uva y el de vino salen del vino, no de la petición.
        assertThat(botella.getValue().tipoUvaId()).isEqualTo(5L);
        assertThat(botella.getValue().tipoVinoId()).isEqualTo(6L);
        assertThat(result.cantidad()).isEqualTo(50);
    }

    @Test
    void embotellar_etiquetaTraseraEnElHuecoDelantero_rechazaSinTocarStock() {
        when(vinoService.findById(1L)).thenReturn(
                new VinoResponse(1L, "Malbec", null, null, null, null, null, null));
        when(barricaService.findById(10L)).thenReturn(barrica(10L, 1L, "100"));
        when(etiquetaService.findById(7L)).thenReturn(etiqueta(7L, "Trasera Reserva", PosicionEtiqueta.TRASERA));

        assertThatThrownBy(() -> embotellarService.embotellar(new EmbotellarRequest(1L, 10L, 10, 2L, 3L, 7L, 7L, null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Trasera Reserva")
                .hasMessageContaining("DELANTERA");
        verify(barricaService, never()).decrementarCantidad(any(), any(), any());
        verify(etiquetaService, never()).decrementarCantidad(any(), anyInt(), any());
        verifyNoInteractions(botellaService);
    }

    @Test
    void embotellar_etiquetaDelanteraEnElHuecoTrasero_rechaza() {
        when(vinoService.findById(1L)).thenReturn(
                new VinoResponse(1L, "Malbec", null, null, null, null, null, null));
        when(barricaService.findById(10L)).thenReturn(barrica(10L, 1L, "100"));
        when(etiquetaService.findById(4L)).thenReturn(etiqueta(4L, "Delantera", PosicionEtiqueta.DELANTERA));

        assertThatThrownBy(() -> embotellarService.embotellar(new EmbotellarRequest(1L, 10L, 10, 2L, 3L, 4L, 4L, null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("TRASERA");
        verifyNoInteractions(botellaService);
    }

    @Test
    void embotellar_barricaConOtroVino_rechazaSinTocarStock() {
        when(vinoService.findById(1L)).thenReturn(
                new VinoResponse(1L, "Malbec", null, null, null, null, null, null));
        when(barricaService.findById(10L)).thenReturn(barrica(10L, 2L, "100"));

        assertThatThrownBy(() -> embotellarService.embotellar(new EmbotellarRequest(1L, 10L, 10, 2L, 3L, 4L, 7L, null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no contiene el vino 'Malbec'");
        verify(barricaService, never()).decrementarCantidad(any(), any(), any());
        verifyNoInteractions(corchoService, botellaService);
    }

    @Test
    void embotellar_barricaVaciada_rechaza() {
        when(vinoService.findById(1L)).thenReturn(
                new VinoResponse(1L, "Malbec", null, null, null, null, null, null));
        when(barricaService.findById(10L)).thenReturn(barrica(10L, null, "0"));

        assertThatThrownBy(() -> embotellarService.embotellar(new EmbotellarRequest(1L, 10L, 10, 2L, 3L, 4L, 7L, null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no contiene");
        verifyNoInteractions(botellaService);
    }

    @Test
    void calcularOpciones_ofreceCadaBarricaDelVinoConLitros() {
        when(vinoService.findById(1L)).thenReturn(
                new VinoResponse(1L, "Malbec", null, null, null, null, null, null));
        when(barricaService.findByVinoId(1L)).thenReturn(List.of(
                barrica(10L, 1L, "1.5"), barrica(11L, 1L, "0"), barrica(12L, 1L, "0.75")));
        when(corchoService.findAll(any())).thenReturn(Page.empty());
        when(canulaService.findAll(any())).thenReturn(Page.empty());
        when(etiquetaService.findAll(any())).thenReturn(Page.empty());

        var opciones = embotellarService.calcularOpciones(1L);

        // La barrica 11 está a cero: no se ofrece.
        assertThat(opciones.barricas()).extracting(o -> o.barrica().id()).containsExactly(10L, 12L);
        assertThat(opciones.barricas().getFirst().tamanos())
                .extracting(OpcionTamano::nombre, OpcionTamano::maxBotellas)
                .contains(tuple("750 ml", 2), tuple("Magnum (1.5 L)", 1));
        assertThat(opciones.barricas().get(1).tamanos())
                .extracting(OpcionTamano::nombre).doesNotContain("1 L", "Magnum (1.5 L)");
    }

    @Test
    void embotellar_conLitrosPersonalizados() {
        etiquetasCorrectas();
        when(vinoService.findById(1L)).thenReturn(
                new VinoResponse(1L, "Malbec", null, null, null, null, null, null));

        when(corchoService.findById(2L)).thenReturn(
                new CorchoResponse(2L, "Corcho", 200, null, 100L, null, null));

        when(canulaService.findById(3L)).thenReturn(
                new CanulaResponse(3L, "Cánula", 200, null, 200L, null, null));

        when(barricaService.findById(10L)).thenReturn(
                barrica(10L, 1L, null));

        when(botellaService.create(any(BotellaRequest.class), any(OrigenMovimiento.class))).thenReturn(
                new BotellaResponse(1L, LocalDateTime.now(), null, 10,
                        1L, 5L, 300L, 100L, 6L, 200L, 4L, 7L, null, null));

        var request = new EmbotellarRequest(1L, 10L, 10, 2L, 3L, 4L, 7L, new BigDecimal("1.5"));
        embotellarService.embotellar(request);

        // 10 botellas * 1.5 litros = 15 litros
        verify(barricaService).decrementarCantidad(eq(10L), eq(new BigDecimal("15.0")), any(OrigenMovimiento.class));
    }
}
