import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ApiService, mensajeError } from './api.service';

describe('mensajeError', () => {
  it('usa el detail del ProblemDetail', () => {
    const err = { error: { detail: 'Stock insuficiente de botellas (disponible: 8, solicitado: 20)' } };
    expect(mensajeError(err)).toBe('Stock insuficiente de botellas (disponible: 8, solicitado: 20)');
  });

  it('añade los errores de validación por campo', () => {
    const err = { error: { detail: 'Error de validación', errores: ['cantidad: debe ser mayor que 0', 'botellaId: no debe ser nulo'] } };
    expect(mensajeError(err)).toBe('Error de validación · cantidad: debe ser mayor que 0 · botellaId: no debe ser nulo');
  });

  it('usa el texto por defecto si la respuesta no es un ProblemDetail', () => {
    expect(mensajeError({ error: null }, 'No se pudo guardar')).toBe('No se pudo guardar');
    expect(mensajeError(undefined)).toBe('No se pudo completar la operación');
  });
});

describe('ApiService', () => {
  let api: ApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    api = TestBed.inject(ApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('getPage envía página, tamaño y solo los filtros con valor', () => {
    api.getPage('ventas', 2, 20, { desde: '2026-12-01', hasta: null, botellaId: undefined, tipo: '', vinoId: 0 }).subscribe();

    const req = http.expectOne(r => r.url === '/api/ventas');
    expect(req.request.params.get('page')).toBe('2');
    expect(req.request.params.get('size')).toBe('20');
    expect(req.request.params.get('desde')).toBe('2026-12-01');
    // 0 es un valor válido; nulo, indefinido y vacío no se envían.
    expect(req.request.params.get('vinoId')).toBe('0');
    expect(req.request.params.has('hasta')).toBe(false);
    expect(req.request.params.has('botellaId')).toBe(false);
    expect(req.request.params.has('tipo')).toBe(false);
    req.flush({ content: [], totalElements: 0, totalPages: 0, number: 2, size: 20 });
  });

  it('put envía la versión de la ficha en If-Match solo si la hay', () => {
    api.put('corchos/3', { nombre: 'x' }, 4).subscribe();
    expect(http.expectOne('/api/corchos/3').request.headers.get('If-Match')).toBe('4');
    api.put('corchos/3', { nombre: 'x' }).subscribe();
    expect(http.expectOne('/api/corchos/3').request.headers.has('If-Match')).toBe(false);
  });

  it('una escritura idéntica a otra en marcha no se envía dos veces; terminada la primera, sí', () => {
    const respuestas: unknown[] = [];
    const crear = (nombre: string) => api.post('corchos', { nombre }).subscribe({ next: r => respuestas.push(r), error: () => respuestas.push('error') });
    crear('a');
    crear('a');
    crear('b');
    const [a, b, ...resto] = http.match('/api/corchos');
    expect(resto).toHaveLength(0);
    a.flush({ id: 1 });
    b.flush(null, { status: 500, statusText: 'Error' });
    expect(respuestas).toEqual([{ id: 1 }, { id: 1 }, 'error']);

    // También tras un fallo se puede reintentar.
    crear('a');
    crear('b');
    expect(http.match('/api/corchos')).toHaveLength(2);
  });

  it('escanear codifica el código en la URL', () => {
    api.escanear('BOT 1/2').subscribe();
    http.expectOne('/api/escaneo/BOT%201%2F2').flush({ tipo: 'botella', id: 1, nombre: 'x', detalle: {} });
  });
});
