import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { RecepcionComponent } from './recepcion.component';

describe('RecepcionComponent', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let componente: RecepcionComponent;
  const texto = () => (harness.routeNativeElement as HTMLElement).textContent ?? '';

  async function abrir(url: string) {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([{ path: 'recepcion', component: RecepcionComponent }])]
    });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
    componente = await harness.navigateByUrl(url, RecepcionComponent);
    await harness.fixture.whenStable();
  }
  const noEncontrado = () => http.expectOne('/api/escaneo/841').flush({ detail: 'No' }, { status: 404, statusText: 'Not Found' });

  afterEach(() => http.verify());

  it('con un código conocido da entrada con la referencia y queda lista para el siguiente', async () => {
    await abrir('/recepcion?codigo=841');
    http.expectOne('/api/escaneo/841').flush({ tipo: 'corcho', id: 3, nombre: 'Natural 45', detalle: { cantidad: 100 } });
    harness.detectChanges();
    expect(texto()).toContain('Ahora hay 100 uds.');

    componente.referencia = 'Albarán 7';
    componente.cantidad = 50;
    componente.guardar();
    const entrada = http.expectOne('/api/movimientos/entrada');
    expect(entrada.request.body).toEqual({ tipo: 'CORCHO', entidadId: 3, cantidad: 50, referencia: 'Albarán 7', observaciones: null });
    entrada.flush({ cantidadResultante: 150 });
    harness.detectChanges();

    expect(componente.material()).toBeNull();
    expect(componente.referencia).toBe('Albarán 7');
    expect(texto()).toContain('Recibido: 50 uds. de Natural 45');
  });

  it('con un código nuevo crea la ficha a 0 y, si falla la entrada, reintenta solo la entrada', async () => {
    await abrir('/recepcion?codigo=841');
    noEncontrado();
    harness.detectChanges();
    expect(texto()).toContain('Código sin ficha');

    Object.assign(componente.ficha, { tipo: 'PRODUCTO_ENOLOGICO', nombre: 'Bentonita', unidad: 'KILOGRAMO' });
    componente.cantidad = 2.5;
    componente.guardar();
    const alta = http.expectOne('/api/productos-enologicos');
    expect(alta.request.body).toEqual({
      nombre: 'Bentonita', cantidad: 0, umbralWarning: null, codigoBarras: '841', tipoProductoEnologicoId: null,
      unidad: 'KILOGRAMO', fechaCaducidad: null
    });
    alta.flush({ id: 8, nombre: 'Bentonita', unidad: 'KILOGRAMO' });
    http.expectOne('/api/movimientos/entrada').flush(null, { status: 500, statusText: 'Error' });
    expect(componente.error()).toContain('La ficha está creada');

    componente.guardar();
    http.expectNone('/api/productos-enologicos');
    http.expectOne('/api/movimientos/entrada').flush({ cantidadResultante: 2.5 });
    expect(componente.recibidos()[0]).toMatchObject({ nombre: 'Bentonita', cantidad: 2.5, unidad: 'kg', marca: 'Nuevo' });
  });

  it('asocia el código a una ficha que no tenía y le da entrada', async () => {
    await abrir('/recepcion?codigo=841');
    noEncontrado();
    componente.elegirModo('ASOCIAR');
    componente.ficha.tipo = 'CORCHO';
    componente.cambiarTipo();
    http.expectOne('/api/corchos?page=0&size=500').flush({ content: [
      { id: 1, nombre: 'Con código', cantidad: 5, codigoBarras: 'COR-000001' }, { id: 2, nombre: 'Natural 45', cantidad: 100, codigoBarras: null }
    ] });
    expect(componente.sinCodigo()!.map(e => e.id)).toEqual([2]);

    componente.existente = componente.sinCodigo()![0];
    componente.cantidad = 20;
    componente.guardar();
    const asociar = http.expectOne('/api/escaneo/asociar');
    expect(asociar.request.body).toEqual({ tipo: 'CORCHO', entidadId: 2, codigo: '841' });
    asociar.flush({ tipo: 'corcho', id: 2, nombre: 'Natural 45', detalle: {} });
    http.expectOne('/api/movimientos/entrada').flush({ cantidadResultante: 120 });
    expect(componente.recibidos()[0]).toMatchObject({ nombre: 'Natural 45', queda: 120, marca: 'Código asociado' });
  });

  it('rechaza un código que no es de un material y no confunde un fallo de red con un material nuevo', async () => {
    await abrir('/recepcion?codigo=BAR-1');
    http.expectOne('/api/escaneo/BAR-1').flush({ tipo: 'barrica', id: 1, nombre: 'B-01', detalle: {} });
    expect(componente.error()).toContain('no de un material');
    expect(componente.material()).toBeNull();

    componente.buscar('841');
    http.expectOne('/api/escaneo/841').error(new ProgressEvent('error'));
    expect(componente.codigoNuevo()).toBeNull();
    expect(componente.error()).toContain('No se pudo buscar');
  });
});
