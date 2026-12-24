import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { AnalisisComponent, Analisis, Rango } from './analisis.component';
import { ConfirmacionService } from '../shared/confirmacion.service';

const pagina = <T>(content: T[]) => ({ content, totalElements: content.length, totalPages: 1, number: 0, size: 20 });
const RANGOS: Rango[] = [
  { id: 1, tipoVinoId: null, parametro: 'ACIDEZ_VOLATIL', minimo: null, maximo: 0.8 },
  { id: 2, tipoVinoId: null, parametro: 'PH', minimo: 3.1, maximo: 3.9 },
  { id: 3, tipoVinoId: 5, parametro: 'PH', minimo: 3.3, maximo: 3.6 },
];
const ANALISIS: Analisis[] = [
  { id: 11, barricaId: 1, vinoId: 7, fecha: '2026-12-10', origen: 'INTERNO', laboratorio: null, tareaId: null,
    observaciones: null, usuario: 'admin', valores: { ACIDEZ_VOLATIL: 0.9, PH: 3.5 },
    fueraDeRango: [{ parametro: 'ACIDEZ_VOLATIL', valor: 0.9, minimo: null, maximo: 0.8 }] },
  { id: 10, barricaId: 1, vinoId: 7, fecha: '2026-11-10', origen: 'LABORATORIO', laboratorio: 'Enolab', tareaId: null,
    observaciones: null, usuario: 'admin', valores: { ACIDEZ_VOLATIL: 0.5 }, fueraDeRango: [] },
];

describe('AnalisisComponent', () => {
  beforeEach(() => localStorage.setItem('bodega_usuario', JSON.stringify({ username: 'admin', nombre: null, rol: 'ADMIN' })));
  afterEach(() => localStorage.clear());
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let componente: AnalisisComponent;

  const texto = () => (harness.routeNativeElement as HTMLElement).textContent ?? '';

  async function abrir(url: string, analisis: Analisis[] = ANALISIS) {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([{ path: 'analisis', component: AnalisisComponent }])]
    });
    http = TestBed.inject(HttpTestingController);
    jest.spyOn(TestBed.inject(ConfirmacionService), 'avisar').mockResolvedValue();
    harness = await RouterTestingHarness.create();
    componente = await harness.navigateByUrl(url, AnalisisComponent);
    http.expectOne(r => r.url === '/api/barricas').flush(pagina([
      { id: 1, nombre: 'B-01', vinoId: 7 }, { id: 2, nombre: 'Vacía', vinoId: null }, { id: 3, nombre: 'B-03', vinoId: 8 },
    ]));
    http.expectOne(r => r.url === '/api/vinos').flush(pagina([
      { id: 7, nombre: 'Crianza', tipoVinoId: null }, { id: 8, nombre: 'Tinto joven', tipoVinoId: 5 },
    ]));
    http.expectOne('/api/analisis/rangos').flush(RANGOS);
    http.expectOne(r => r.url === '/api/analisis').flush(pagina(analisis));
    http.expectOne(r => r.url === '/api/catalogo/tipos-vino').flush(pagina([{ id: 5, nombre: 'Tinto' }]));
    harness.detectChanges();
  }

  afterEach(() => {
    http.verify();
    jest.restoreAllMocks();
  });

  it('con un recipiente filtra, dibuja la evolución de cada parámetro y marca lo que está fuera de rango', async () => {
    await abrir('/analisis?barricaId=1');

    expect(componente.filtroBarrica()).toBe(1);
    // Solo la acidez volátil tiene dos valores: una gráfica, del más antiguo al último.
    const series = componente.series();
    expect(series.map(s => s.parametro)).toEqual(['ACIDEZ_VOLATIL']);
    expect(series[0].puntos.map(p => p.valor)).toEqual([0.5, 0.9]);
    expect(series[0].puntos.map(p => p.fuera)).toEqual([false, true]);
    expect(series[0].banda).not.toBeNull();
    expect(texto()).toContain('Fuera de rango: Acidez volátil 0.9 (máx. 0.8)');
    expect(texto()).toContain('Enolab');
  });

  it('desde una tarea de controles abre el alta con recipiente y tarea, avisa al escribir fuera de rango y envía', async () => {
    await abrir('/analisis?nueva=1&barricaId=3&tareaId=40', []);

    expect(componente.formAbierto()).toBe(true);
    expect(componente.form.barricaId).toBe(3);
    expect(componente.form.tareaId).toBe(40);
    // B-03 tiene un vino de tipo 5: su rango de pH (3.3–3.6) sustituye al general.
    componente.form.valores.PH = 3.8;
    componente.tocar();
    expect(componente.fueraForm('PH')).toBe('Fuera de rango (3.3–3.6)');
    componente.form.valores.PH = 3.5;
    componente.tocar();
    expect(componente.fueraForm('PH')).toBeNull();

    componente.guardar();
    const peticion = http.expectOne({ method: 'POST', url: '/api/analisis' });
    expect(peticion.request.body).toEqual(expect.objectContaining({
      barricaId: 3, tareaId: 40, origen: 'INTERNO', valores: { PH: 3.5 }, laboratorio: null,
    }));
    peticion.flush({ ...ANALISIS[1], id: 12, barricaId: 3, tareaId: 40, valores: { PH: 3.5 } });
    http.expectOne(r => r.url === '/api/analisis').flush(pagina([]));
    expect(componente.formAbierto()).toBe(false);
  });

  it('no envía un análisis sin ningún valor', async () => {
    await abrir('/analisis', []);
    componente.nuevo(1);
    componente.guardar();
    expect(componente.errorForm()).toBe('Escribe al menos un valor medido.');
  });
});
