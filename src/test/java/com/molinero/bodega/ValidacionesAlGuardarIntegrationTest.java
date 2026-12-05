package com.molinero.bodega;

import com.molinero.bodega.barrica.BarricaRequest;
import com.molinero.bodega.barrica.BarricaService;
import com.molinero.bodega.botella.BotellaRequest;
import com.molinero.bodega.botella.BotellaService;
import com.molinero.bodega.canula.CanulaRequest;
import com.molinero.bodega.canula.CanulaService;
import com.molinero.bodega.catalogo.CatalogoService;
import com.molinero.bodega.catalogo.TipoCatalogo;
import com.molinero.bodega.corcho.CorchoRequest;
import com.molinero.bodega.corcho.CorchoService;
import com.molinero.bodega.etiqueta.EtiquetaRequest;
import com.molinero.bodega.etiqueta.EtiquetaService;
import com.molinero.bodega.etiqueta.PosicionEtiqueta;
import com.molinero.bodega.lote.LoteRequest;
import com.molinero.bodega.lote.LoteService;
import com.molinero.bodega.movimiento.MotivoMovimiento;
import com.molinero.bodega.movimiento.OrigenMovimiento;
import com.molinero.bodega.tarea.TareaRequest;
import com.molinero.bodega.tarea.TareaService;
import com.molinero.bodega.tarea.TipoTarea;
import com.molinero.bodega.vino.VinoRequest;
import com.molinero.bodega.vino.VinoService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Referencias y cantidades que antes se guardaban sin comprobar y fallaban más tarde. */
@SpringBootTest
@Transactional
class ValidacionesAlGuardarIntegrationTest {

    private static final LocalDateTime MANANA = LocalDateTime.now().plusDays(1);
    private static final OrigenMovimiento AJUSTE = OrigenMovimiento.de(MotivoMovimiento.AJUSTE);

    @Autowired private BarricaService barricaService;
    @Autowired private VinoService vinoService;
    @Autowired private CorchoService corchoService;
    @Autowired private CanulaService canulaService;
    @Autowired private EtiquetaService etiquetaService;
    @Autowired private LoteService loteService;
    @Autowired private CatalogoService catalogoService;
    @Autowired private TareaService tareaService;
    @Autowired private BotellaService botellaService;

    @Test
    void codigoBotPuestoAMano_seRechazaEnCualquierEntidad() {
        assertThatThrownBy(() -> corchoService.create(new CorchoRequest("Corcho", 1, null, null, "bot-000123")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("se reservan para los que se generan para las botellas");
        assertThatThrownBy(() -> botellaService.create(botella("BOT-000123")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void botellaSinCodigo_recibeElGenerado_yLoConservaAlEditar() {
        var botella = botellaService.create(botella(null));
        assertThat(botella.codigoBarras()).isEqualTo("BOT-%06d".formatted(botella.id()));

        var editada = botellaService.update(botella.id(), botella(botella.codigoBarras()));
        assertThat(editada.codigoBarras()).isEqualTo(botella.codigoBarras());
    }

    @Test
    void descuentosYAumentosDeStock_rechazanCantidadesNoPositivas() {
        var corcho = corchoService.create(new CorchoRequest("Corcho", 10, null, null, null)).id();
        var botella = botellaService.create(botella(null)).id();
        var barrica = barricaService.create(barrica(new BigDecimal("100"))).id();

        assertThatThrownBy(() -> corchoService.decrementarCantidad(corcho, -5, AJUSTE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> botellaService.incrementarCantidad(botella, 0, AJUSTE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> barricaService.decrementarCantidad(barrica, new BigDecimal("-1"), AJUSTE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(corchoService.findById(corcho).cantidad()).isEqualTo(10);
    }

    @Test
    void tipoInexistenteEnCualquierModulo_da404() {
        assertThatThrownBy(() -> corchoService.create(new CorchoRequest("Corcho", 1, null, 999_999L, null)))
                .isInstanceOf(EntityNotFoundException.class).hasMessageContaining("Tipos de corcho");
        assertThatThrownBy(() -> etiquetaService.create(
                new EtiquetaRequest("Frontal", 1, null, PosicionEtiqueta.DELANTERA, 999_999L, null)))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> barricaService.create(new BarricaRequest("B", new BigDecimal("225"), BigDecimal.ZERO,
                null, null, null, null, 999_999L, null, null)))
                .isInstanceOf(EntityNotFoundException.class);

        var tipo = catalogoService.create(TipoCatalogo.CORCHO, "Corcho de prueba").id();
        assertThat(corchoService.create(new CorchoRequest("Corcho", 1, null, tipo, null)).tipoCorchoId()).isEqualTo(tipo);
    }

    @Test
    void loteConVinos_noSeBorra_ySinVinosSi() {
        var lote = loteService.create(new LoteRequest("L-USO", 2024, null, null, null, null)).id();
        var vino = vinoService.create(vino(null, null, lote)).id();

        assertThatThrownBy(() -> loteService.delete(lote))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("No se puede borrar el lote 'L-USO': está en uso (vinos: 1)");

        vinoService.delete(vino);
        loteService.delete(lote);
        assertThatThrownBy(() -> loteService.findById(lote)).isInstanceOf(EntityNotFoundException.class);
    }

    private static BotellaRequest botella(String codigo) {
        return new BotellaRequest(null, null, 12, null, null, null, null, null, null, null, null, codigo);
    }

    @Test
    void barricaConMasLitrosQueSuCapacidad_seRechaza() {
        assertThatThrownBy(() -> barricaService.create(barrica(new BigDecimal("226"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("La cantidad (226) excede la capacidad de la barrica (225)");

        assertThat(barricaService.create(barrica(new BigDecimal("225"))).cantidad()).isEqualByComparingTo("225");
    }

    @Test
    void vinoConTipoOLoteInexistente_da404() {
        assertThatThrownBy(() -> vinoService.create(vino(999_999L, null, null)))
                .isInstanceOf(EntityNotFoundException.class).hasMessageContaining("999999");
        assertThatThrownBy(() -> vinoService.create(vino(null, 999_999L, null)))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> vinoService.create(vino(null, null, 999_999L)))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void vinoConTipoYLoteExistentes_seGuarda() {
        var uva = catalogoService.create(TipoCatalogo.UVA, "Uva de prueba").id();
        var tipo = catalogoService.create(TipoCatalogo.VINO, "Vino de prueba").id();
        var lote = loteService.create(new LoteRequest("L-PRUEBA", 2025, null, null, null, null)).id();

        var vino = vinoService.create(vino(uva, tipo, lote));

        assertThat(vino.loteId()).isEqualTo(lote);
    }

    @Test
    void catalogoNoAdmiteNombresRepetidos_sinDistinguirMayusculas() {
        var tinto = catalogoService.create(TipoCatalogo.VINO, "Clarete");

        assertThatThrownBy(() -> catalogoService.create(TipoCatalogo.VINO, " clarete "))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ya existe 'clarete'");
        var otro = catalogoService.create(TipoCatalogo.VINO, "Rancio");
        assertThatThrownBy(() -> catalogoService.update(TipoCatalogo.VINO, otro.id(), "CLARETE"))
                .isInstanceOf(IllegalStateException.class);

        // Renombrarse a sí mismo (cambiando mayúsculas) sí vale, y el mismo nombre en otro catálogo también.
        assertThat(catalogoService.update(TipoCatalogo.VINO, tinto.id(), "clarete").nombre()).isEqualTo("clarete");
        assertThat(catalogoService.create(TipoCatalogo.UVA, "Clarete").nombre()).isEqualTo("Clarete");
    }

    @Test
    void embotelladoProgramadoConMaterialInexistente_da404AlCrearla() {
        var m = materiales();

        assertThatThrownBy(() -> tareaService.crear(embotellado(m, 999_999L, m.delantera(), m.trasera())))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void embotelladoProgramadoConEtiquetasCambiadas_da409AlCrearla() {
        var m = materiales();

        assertThatThrownBy(() -> tareaService.crear(embotellado(m, m.corcho(), m.trasera(), m.delantera())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("es TRASERA y se ha elegido como DELANTERA");
    }

    @Test
    void embotelladoProgramadoCorrecto_seCreaAunqueLaBarricaAunNoTengaElVino() {
        var m = materiales();

        var tarea = tareaService.crear(embotellado(m, m.corcho(), m.delantera(), m.trasera()));

        assertThat(tarea.id()).isNotNull();
    }

    private record Materiales(Long barrica, Long vino, Long corcho, Long canula, Long delantera, Long trasera) {
    }

    private Materiales materiales() {
        return new Materiales(
                barricaService.create(barrica(BigDecimal.ZERO)).id(),
                vinoService.create(vino(null, null, null)).id(),
                corchoService.create(new CorchoRequest("Corcho", 10, null, null, null)).id(),
                canulaService.create(new CanulaRequest("Cánula", 10, null, null, null)).id(),
                etiquetaService.create(new EtiquetaRequest("Frontal", 10, null, PosicionEtiqueta.DELANTERA, null, null)).id(),
                etiquetaService.create(new EtiquetaRequest("Contra", 10, null, PosicionEtiqueta.TRASERA, null, null)).id());
    }

    private static TareaRequest embotellado(Materiales m, Long corcho, Long delantera, Long trasera) {
        return new TareaRequest(TipoTarea.EMBOTELLADO, MANANA, m.barrica(), m.vino(), null, 6, null,
                corcho, m.canula(), delantera, trasera, null);
    }

    private static BarricaRequest barrica(BigDecimal cantidad) {
        return new BarricaRequest("Barrica", new BigDecimal("225"), cantidad, null, null, null, null, null, null, null);
    }

    private static VinoRequest vino(Long tipoUva, Long tipoVino, Long lote) {
        return new VinoRequest("Vino", null, BigDecimal.ONE, tipoUva, tipoVino, lote, null);
    }
}
