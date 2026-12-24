import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { MovimientoListComponent } from './movimiento-list.component';

const pagina = <T>(content: T[]) => ({ content, totalElements: content.length, totalPages: 1, number: 0, size: 20 });
const CORCHOS = [{ id: 3, nombre: 'Natural 45', codigoBarras: null, cantidad: 100 }];
const MOVIMIENTO = {
  id: 9, tipo: 'CORCHO', entidadId: 3, nombreEntidad: 'Natural 45', motivo: 'ENTRADA', cantidad: 50,
  cantidadResultante: 150, fecha: '2026-12-05T10:00:00', usuario: 'admin', referencia: 'Albarán 7', observaciones: null
};

describe('MovimientoListComponent', () => {
  beforeEach(() => localStorage.setItem('bodega_usuario', JSON.stringify({ username: 'admin', nombre: null, rol: 'ADMIN' })));
  afterEach(() => localStorage.clear());
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let componente: MovimientoListComponent;
  const texto = () => (harness.routeNativeElement as HTMLElement).textContent ?? '';

  async function abrir(url: string) {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(),
        provideRouter([{ path: 'movimientos', component: MovimientoListComponent }])]
    });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
    componente = await harness.navigateByUrl(url, MovimientoListComponent);
  }

  afterEach(() => http.verify());

  it('desde la ficha filtra por el elemento y muestra el historial', async () => {
    await abrir('/movimientos?tipo=CORCHO&entidadId=3');
    http.expectOne('/api/corchos?page=0&size=500').flush(pagina(CORCHOS));
    const lista = http.expectOne(r => r.url === '/api/movimientos');
    expect(lista.request.params.get('tipo')).toBe('CORCHO');
    expect(lista.request.params.get('entidadId')).toBe('3');
    lista.flush(pagina([MOVIMIENTO]));
    harness.detectChanges();

    expect(texto()).toContain('Natural 45');
    expect(texto()).toContain('+50');
    expect(texto()).toContain('Albarán 7');
  });

  it('con accion=entrada abre el alta con el elemento elegido y envía la entrada', async () => {
    await abrir('/movimientos?tipo=CORCHO&entidadId=3&accion=entrada');
    http.match('/api/corchos?page=0&size=500').forEach(r => r.flush(pagina(CORCHOS)));
    http.expectOne(r => r.url === '/api/movimientos').flush(pagina([]));
    harness.detectChanges();

    expect(componente.modo()).toBe('entrada');
    expect(componente.form.entidadId).toBe(3);
    expect(componente.stockActual()).toBe(100);
    componente.form.cantidad = 50;
    componente.form.referencia = 'Albarán 7';
    expect(componente.resultado()).toBe(150);

    componente.guardar();
    const alta = http.expectOne({ method: 'POST', url: '/api/movimientos/entrada' });
    expect(alta.request.body).toEqual({ tipo: 'CORCHO', entidadId: 3, cantidad: 50, referencia: 'Albarán 7', observaciones: null });
    alta.flush(MOVIMIENTO);
    http.match('/api/corchos?page=0&size=500').forEach(r => r.flush(pagina(CORCHOS)));
    http.expectOne(r => r.url === '/api/movimientos').flush(pagina([MOVIMIENTO]));
    harness.detectChanges();

    expect(componente.modo()).toBeNull();
    expect(texto()).toContain('quedan 150');
  });

  it('el ajuste exige motivo y muestra el error del backend sin cerrar', async () => {
    await abrir('/movimientos');
    http.expectOne(r => r.url === '/api/movimientos').flush(pagina([]));
    componente.openForm('ajuste', 'CORCHO', 3);
    http.expectOne('/api/corchos?page=0&size=500').flush(pagina(CORCHOS));
    componente.form.cantidad = 2.5;
    expect(componente.formValido()).toBe(false);
    componente.form.observaciones = 'Recuento';
    expect(componente.formValido()).toBe(true);

    componente.guardar();
    http.expectOne({ method: 'POST', url: '/api/movimientos/ajuste' }).flush(
      { detail: 'La cantidad de corcho debe ser un número entero de unidades' }, { status: 400, statusText: 'Bad Request' });
    harness.detectChanges();

    expect(componente.modo()).toBe('ajuste');
    expect(texto()).toContain('debe ser un número entero');
  });

  it('las barricas no se ofrecen para entradas', async () => {
    await abrir('/movimientos');
    http.expectOne(r => r.url === '/api/movimientos').flush(pagina([]));
    componente.openForm('entrada', 'BARRICA', 1);
    expect(componente.form.tipo).toBeNull();
    expect(componente.tiposForm().map(t => t.tipo)).not.toContain('BARRICA');
  });

  it('el operario solo da entrada a materiales y no puede ajustar', async () => {
    localStorage.setItem('bodega_usuario', JSON.stringify({ username: 'ana', nombre: null, rol: 'OPERARIO' }));
    await abrir('/movimientos?accion=ajuste');
    http.expectOne(r => r.url === '/api/movimientos').flush(pagina([]));
    harness.detectChanges();
    expect(componente.modo()).toBeNull();
    const guia = (clave: string) => harness.routeNativeElement!.querySelector(`[data-guia="${clave}"]`);
    expect(guia('movimientos-entrada')).not.toBeNull();
    expect(guia('movimientos-ajuste')).toBeNull();

    componente.openForm('entrada', 'BOTELLA', 1);
    expect(componente.form.tipo).toBeNull();
    expect(componente.tiposForm().map(t => t.tipo)).toEqual(['CORCHO', 'CANULA', 'ETIQUETA', 'PRODUCTO_ENOLOGICO', 'MATERIAL_AUXILIAR']);
  });
});
