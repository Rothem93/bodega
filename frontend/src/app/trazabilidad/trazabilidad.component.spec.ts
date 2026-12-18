import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Evento, FichaBotella, TrazabilidadComponent } from './trazabilidad.component';

const pagina = <T>(content: T[]) => ({ content, totalElements: content.length, totalPages: 1, number: 0, size: 1000 });

const evento = (e: Partial<Evento>): Evento => ({
  fecha: '2026-12-01T10:00:00', tipo: 'TRASIEGO', barricaId: 1, barrica: 'B-01', vinoId: 7, vino: 'Tempranillo',
  descripcion: '', usuario: 'admin', referencia: 'Operación #1', alerta: false, ...e,
});

const FICHA: FichaBotella = {
  botellaId: 5, codigoBarras: 'BOT-000005', fechaEmbotellado: '2026-12-10T12:00:00', cantidad: 12,
  vinoId: 9, vino: 'Coupage 60/40', lote: null, barricaId: 3, barrica: 'Depósito 1',
  composicion: [
    { vinoId: 7, vino: 'Tempranillo', litros: 120, porcentaje: 60 },
    { vinoId: 8, vino: 'Garnacha', litros: 80, porcentaje: 40 },
  ],
  recipientes: ['B-01', 'Depósito 1'],
  eventos: [
    evento({ fecha: '2026-12-10T12:00:00', tipo: 'EMBOTELLADO', barricaId: 3, barrica: 'Depósito 1', vinoId: 9, vino: 'Coupage 60/40', descripcion: 'Embotellado: 12 botellas de Depósito 1', referencia: 'Botella #5' }),
    evento({ tipo: 'TRATAMIENTO', descripcion: 'Tratamiento con Sulfuroso: 11.25 g (5 g/hL)' }),
    evento({ fecha: '2026-11-20T00:00:00', tipo: 'ANALISIS', descripcion: 'Análisis: Acidez volátil 0.9 g/L acético', alerta: true, referencia: 'Análisis #2' }),
  ],
};

describe('TrazabilidadComponent', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  const texto = () => (harness.routeNativeElement as HTMLElement).textContent ?? '';

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(),
        provideRouter([{ path: 'trazabilidad', component: TrazabilidadComponent }])],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('?botellaId= muestra la ficha de la botella con su composición, recorrido y tratamientos', async () => {
    harness = await RouterTestingHarness.create();
    await harness.navigateByUrl('/trazabilidad?botellaId=5', TrazabilidadComponent);
    http.expectOne(r => r.url === '/api/vinos').flush(pagina([{ id: 9, nombre: 'Coupage 60/40' }]));
    http.expectOne(r => r.url === '/api/botellas').flush(pagina([{ id: 5, vinoId: 9, fechaEmbotellado: null, codigoBarras: 'BOT-000005', cantidad: 12 }]));
    http.expectOne('/api/trazabilidad/botella/5').flush(FICHA);
    harness.detectChanges();

    expect(texto()).toContain('Botella #5');
    expect(texto()).toContain('Garnacha · 80 L · 40 %');
    expect(texto()).toContain('B-01 → Depósito 1');
    expect(texto()).toContain('Tratamiento con Sulfuroso');
    const alerta = (harness.routeNativeElement as HTMLElement).querySelector('li.alerta');
    expect(alerta?.textContent).toContain('Acidez volátil 0.9');
  });

  it('?barricaId= pide el historial del recipiente y filtra por tipo', async () => {
    harness = await RouterTestingHarness.create();
    const componente = await harness.navigateByUrl('/trazabilidad?barricaId=1', TrazabilidadComponent);
    http.expectOne(r => r.url === '/api/barricas').flush(pagina([{ id: 1, nombre: 'B-01' }]));
    http.expectOne('/api/trazabilidad/barrica/1').flush([
      evento({ descripcion: 'Trasiego de 190 L a B-02 (190 L)' }),
      evento({ tipo: 'LLENADO', descripcion: '+200 L (queda en 200 L)', referencia: 'Movimiento #4' }),
    ]);
    harness.detectChanges();

    expect(componente.tipo()).toBe('barrica');
    expect(texto()).toContain('Todo (2)');
    componente.filtro.set('LLENADO');
    harness.detectChanges();
    expect(texto()).toContain('+200 L');
    expect(texto()).not.toContain('Trasiego de 190 L');
  });
});
