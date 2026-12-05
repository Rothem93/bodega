import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { CatalogoOpcionesService } from './catalogo-opciones.service';

const pagina = (content: { id: number; nombre: string }[]) =>
  ({ content, totalElements: content.length, totalPages: 1, number: 0, size: 500 });

describe('CatalogoOpcionesService', () => {
  let servicio: CatalogoOpcionesService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    servicio = TestBed.inject(CatalogoOpcionesService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('carga cada catálogo una sola vez y lo comparte', () => {
    const a = servicio.opciones('tipos-corcho');
    const b = servicio.opciones('tipos-corcho');
    http.expectOne(r => r.url === '/api/catalogo/tipos-corcho').flush(pagina([{ id: 1, nombre: 'Natural' }]));

    expect(a()).toEqual([{ id: 1, nombre: 'Natural' }]);
    expect(b()).toBe(a());
  });

  it('nombre devuelve el del tipo, "-" sin tipo y #id si no lo encuentra', () => {
    servicio.opciones('tipos-uva');
    http.expectOne(r => r.url === '/api/catalogo/tipos-uva').flush(pagina([{ id: 3, nombre: 'Tempranillo' }]));

    expect(servicio.nombre('tipos-uva', 3)).toBe('Tempranillo');
    expect(servicio.nombre('tipos-uva', null)).toBe('-');
    expect(servicio.nombre('tipos-uva', 99)).toBe('#99');
  });

  it('refrescar vuelve a pedir un catálogo ya cargado y no pide los que no lo están', () => {
    const opciones = servicio.opciones('tipos-barrica');
    http.expectOne(r => r.url === '/api/catalogo/tipos-barrica').flush(pagina([{ id: 1, nombre: 'Acacia' }]));

    servicio.refrescar('tipos-barrica');
    servicio.refrescar('tipos-vino');
    http.expectOne(r => r.url === '/api/catalogo/tipos-barrica')
      .flush(pagina([{ id: 1, nombre: 'Acacia' }, { id: 2, nombre: 'Castaño' }]));

    expect(opciones().map(o => o.nombre)).toEqual(['Acacia', 'Castaño']);
  });

  it('si la carga falla, lo reintenta en la siguiente petición', () => {
    servicio.opciones('tipos-canula');
    http.expectOne(r => r.url === '/api/catalogo/tipos-canula').flush(null, { status: 500, statusText: 'Error' });

    const opciones = servicio.opciones('tipos-canula');
    http.expectOne(r => r.url === '/api/catalogo/tipos-canula').flush(pagina([{ id: 1, nombre: 'Estaño' }]));
    expect(opciones()).toEqual([{ id: 1, nombre: 'Estaño' }]);
  });
});
