import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { BarricaListComponent } from './barrica-list.component';

const pagina = <T>(content: T[]) => ({ content, totalElements: content.length, totalPages: 1, number: 0, size: 20 });
const BARRICA = {
  id: 1, nombre: 'B-1', tipoRecipiente: 'BARRICA', capacidad: 225, cantidad: 0, fechaLlenado: null, fechaVaciado: null,
  graduacion: null, umbralWarning: null, tipoBarricaId: 4, vinoId: null, codigoBarras: null, version: 0,
  tostado: null, anioBarrica: null, usos: 0, zona: null, fila: null, altura: null
};
const DEPOSITO = { ...BARRICA, id: 2, nombre: 'D-1', tipoRecipiente: 'DEPOSITO', capacidad: 5000, tipoBarricaId: null };

/** Barricas, depósitos y tinas en la misma pantalla, con filtro por tipo. */
describe('BarricaListComponent: recipientes', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let componente: BarricaListComponent;

  const texto = () => (harness.routeNativeElement as HTMLElement).textContent ?? '';

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(), provideHttpClientTesting(),
        provideRouter([{ path: 'barricas', component: BarricaListComponent }])
      ]
    });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
    componente = await harness.navigateByUrl('/barricas', BarricaListComponent);
    const listado = http.expectOne(r => r.url === '/api/barricas');
    expect(listado.request.params.has('tipoRecipiente')).toBe(false);
    listado.flush(pagina([BARRICA, DEPOSITO]));
    http.match(r => r.url === '/api/vinos').forEach(r => r.flush(pagina([])));
    http.match(r => r.url.startsWith('/api/catalogo')).forEach(r => r.flush(pagina([{ id: 4, nombre: 'Roble francés' }])));
    harness.detectChanges();
  });

  afterEach(() => http.verify());

  it('muestra el tipo de cada recipiente', () => {
    expect(texto()).toContain('Recipientes');
    expect(texto()).toContain('Depósito');
    expect(texto()).toContain('Roble francés');
  });

  it('el filtro pide solo ese tipo al backend y el alta nace con él', () => {
    componente.filtrar('DEPOSITO');
    const filtrado = http.expectOne(r => r.url === '/api/barricas');
    expect(filtrado.request.params.get('tipoRecipiente')).toBe('DEPOSITO');
    expect(filtrado.request.params.get('page')).toBe('0');
    filtrado.flush(pagina([DEPOSITO]));

    componente.openForm();
    expect(componente.form.tipoRecipiente).toBe('DEPOSITO');
  });

  it('pasar a depósito quita el tipo de barrica, que solo vale para barricas', () => {
    componente.openForm({ ...BARRICA, tipoRecipiente: 'BARRICA' });
    http.expectOne(r => r.url === '/api/operaciones').flush(pagina([]));
    componente.form.tipoRecipiente = 'DEPOSITO';
    componente.cambiarRecipiente('DEPOSITO');
    harness.detectChanges();

    expect(componente.form.tipoBarricaId).toBeNull();
    expect(document.getElementById('barrica-tipoBarricaId')).toBeNull();
  });
});
