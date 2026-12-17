import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { CodigosComponent, enHojas } from './codigos.component';

const pagina = <T>(content: T[]) => ({ content, totalElements: content.length, totalPages: 1, number: 0, size: 500 });
const CORCHOS = [
  { id: 1, nombre: 'Natural 45mm', codigoBarras: 'C-1' },
  { id: 2, nombre: 'Sintético', codigoBarras: null },
  { id: 3, nombre: 'Colmatado', codigoBarras: null },
];

describe('enHojas', () => {
  it('repite cada pegatina y reparte en hojas llenas', () => {
    const hojas = enHojas(['a', 'b', 'c'], 2, 4);
    expect(hojas).toEqual([['a', 'a', 'b', 'b'], ['c', 'c']]);
  });
});

describe('CodigosComponent', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let componente: CodigosComponent;

  const texto = () => (harness.routeNativeElement as HTMLElement).textContent ?? '';

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(), provideHttpClientTesting(),
        provideRouter([{ path: 'codigos', component: CodigosComponent }])
      ]
    });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
    componente = await harness.navigateByUrl('/codigos?tipo=corcho&ids=2,3,99', CodigosComponent);
    const peticion = http.expectOne(r => r.url === '/api/corchos');
    expect(peticion.request.params.get('size')).toBe('500');
    peticion.flush(pagina(CORCHOS));
    harness.detectChanges();
  });

  afterEach(() => http.verify());

  it('marca las fichas que llegan en la URL e ignora las que no existen', () => {
    expect([...componente.elegidas()].sort()).toEqual([2, 3]);
    expect(texto()).toContain('Sin código: se generará');
    expect(texto()).toContain('Preparar 2 etiqueta(s)');
  });

  it('prepara las etiquetas, muestra los códigos asignados y las reparte en hojas', () => {
    componente.copias = 3;
    componente.preparar();
    const peticion = http.expectOne({ method: 'POST', url: '/api/escaneo/etiquetas' });
    expect(peticion.request.body).toEqual({ tipo: 'CORCHO', ids: [2, 3] });
    peticion.flush([
      { tipo: 'corcho', id: 2, codigo: 'COR-000002', nombre: 'Sintético', detalle: null },
      { tipo: 'corcho', id: 3, codigo: 'COR-000003', nombre: 'Colmatado', detalle: null },
    ]);
    harness.detectChanges();

    expect(componente.fichas().find(f => f.id === 2)?.codigoBarras).toBe('COR-000002');
    expect(componente.hojas()).toHaveLength(1);
    expect(componente.hojas()[0]).toHaveLength(6);
    const pegatinas = (harness.routeNativeElement as HTMLElement).querySelectorAll('.pegatina');
    expect(pegatinas).toHaveLength(6);
    expect(pegatinas[0].querySelector('svg')?.getAttribute('aria-label')).toBe('Código COR-000002');
  });

  it('cambiar de tipo carga sus fichas y vacía la selección', () => {
    componente.elegirTipo('barrica');
    http.expectOne(r => r.url === '/api/barricas').flush(pagina([{ id: 7, nombre: 'B-7', codigoBarras: null }]));
    harness.detectChanges();

    expect(componente.elegidas().size).toBe(0);
    expect(texto()).toContain('B-7');
  });

  it('si el backend falla, avisa y no pinta hojas', () => {
    componente.preparar();
    http.expectOne('/api/escaneo/etiquetas').flush({ detail: 'Vino no encontrado: 99' }, { status: 404, statusText: 'Not Found' });
    harness.detectChanges();

    expect(texto()).toContain('Vino no encontrado: 99');
    expect(componente.hojas()).toHaveLength(0);
  });
});
