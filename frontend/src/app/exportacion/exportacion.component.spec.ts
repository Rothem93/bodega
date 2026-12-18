import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ExportacionComponent } from './exportacion.component';

describe('ExportacionComponent', () => {
  let http: HttpTestingController;
  let crearUrl: jest.Mock;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    // jsdom no implementa URL.createObjectURL.
    crearUrl = jest.fn(() => 'blob:fichero');
    Object.assign(URL, { createObjectURL: crearUrl, revokeObjectURL: jest.fn() });
  });

  afterEach(() => http.verify());

  it('pide los movimientos con los filtros rellenos y guarda el fichero con el nombre del servidor', () => {
    const clics: string[] = [];
    jest.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function (this: HTMLAnchorElement) { clics.push(this.download); });
    const fixture = TestBed.createComponent(ExportacionComponent);
    const componente = fixture.componentInstance;
    componente.tipo = 'CORCHO';
    componente.movDesde = '2026-01-01';

    componente.exportar('movimientos');
    expect(componente.ocupado()).toBe('movimientos');
    const peticion = http.expectOne(r => r.url === '/api/exportar/movimientos');
    expect(peticion.request.params.get('tipo')).toBe('CORCHO');
    expect(peticion.request.params.get('desde')).toBe('2026-01-01');
    expect(peticion.request.params.has('hasta')).toBe(false);
    expect(peticion.request.responseType).toBe('blob');
    peticion.flush(new Blob(['Fecha;Tipo']), { headers: { 'Content-Disposition': 'attachment; filename="movimientos_2026-01-01_2026-12-18.csv"' } });

    expect(crearUrl).toHaveBeenCalled();
    expect(clics).toEqual(['movimientos_2026-01-01_2026-12-18.csv']);
    expect(componente.ocupado()).toBeNull();
    expect(componente.aviso()).toBe('Fichero descargado.');
  });

  it('un error del servidor se muestra y libera el botón', () => {
    const componente = TestBed.createComponent(ExportacionComponent).componentInstance;
    componente.exportar('existencias');
    http.expectOne('/api/exportar/existencias').flush(new Blob(), { status: 500, statusText: 'Error' });
    expect(componente.ocupado()).toBeNull();
    expect(componente.error()).toBeTruthy();
  });
});
