import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { CorchoListComponent } from './corcho-list.component';
import { ConfirmacionService } from '../shared/confirmacion.service';

const pagina = <T>(content: T[]) => ({ content, totalElements: content.length, totalPages: 1, number: 0, size: 20 });
const CORCHO = { id: 3, nombre: 'Natural 45mm', cantidad: 100, umbralWarning: null, tipoCorchoId: null, codigoBarras: 'C-1', version: 0 };

/** Los formularios de inventario muestran el error que devuelve el backend en lugar de fallar en silencio. */
describe('CorchoListComponent: errores del backend', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let componente: CorchoListComponent;

  const texto = () => (harness.routeNativeElement as HTMLElement).textContent ?? '';

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(), provideHttpClientTesting(),
        provideRouter([{ path: 'corchos', component: CorchoListComponent }])
      ]
    });
    http = TestBed.inject(HttpTestingController);
    jest.spyOn(TestBed.inject(ConfirmacionService), 'pedir').mockResolvedValue(true);
    harness = await RouterTestingHarness.create();
    componente = await harness.navigateByUrl('/corchos', CorchoListComponent);
    http.expectOne(r => r.url === '/api/corchos').flush(pagina([CORCHO]));
    http.match(r => r.url.startsWith('/api/catalogo')).forEach(r => r.flush([]));
    harness.detectChanges();
  });

  afterEach(() => {
    http.verify();
    jest.restoreAllMocks();
  });

  it('guardar con un código repetido deja el formulario abierto con el motivo', () => {
    componente.openForm();
    componente.form.nombre = 'Otro';
    componente.form.codigoBarras = 'C-1';
    componente.guardar();
    http.expectOne({ method: 'POST', url: '/api/corchos' }).flush(
      { detail: "El código de barras 'C-1' ya está en uso" }, { status: 409, statusText: 'Conflict' });
    harness.detectChanges();

    expect(componente.showForm()).toBe(true);
    expect(texto()).toContain("El código de barras 'C-1' ya está en uso");
  });

  it('mientras guarda, el botón se bloquea y otra pulsación no crea otra ficha; si falla, se puede reintentar', () => {
    const boton = () => (harness.routeNativeElement as HTMLElement).querySelector('button[type=submit]') as HTMLButtonElement;
    componente.openForm();
    componente.form.nombre = 'Doble';
    componente.guardar();
    componente.guardar();
    harness.detectChanges();
    expect(boton().disabled).toBe(true);
    expect(boton().textContent).toContain('Guardando…');

    http.expectOne({ method: 'POST', url: '/api/corchos' }).flush({ detail: 'Fallo' }, { status: 409, statusText: 'Conflict' });
    harness.detectChanges();
    expect(boton().disabled).toBe(false);
  });

  it('los errores de validación se listan campo a campo', () => {
    componente.openForm();
    componente.guardar();
    http.expectOne({ method: 'POST', url: '/api/corchos' }).flush(
      { detail: 'Error de validación', errores: ['nombre: no debe estar vacío'] },
      { status: 400, statusText: 'Bad Request' });
    harness.detectChanges();

    expect(texto()).toContain('nombre: no debe estar vacío');
  });

  it('reabrir el formulario borra el error anterior', () => {
    componente.openForm();
    componente.guardar();
    http.expectOne({ method: 'POST', url: '/api/corchos' }).flush({ detail: 'falló' }, { status: 409, statusText: 'Conflict' });
    componente.closeForm();
    componente.openForm(CORCHO);

    expect(componente.errorForm()).toBeNull();
  });

  it('editar envía la versión de la ficha y no deja tocar el stock', async () => {
    componente.openForm({ ...CORCHO, version: 4 });
    harness.detectChanges();
    await harness.fixture.whenStable();  // ngModel aplica disabled en una microtarea
    const cantidad = (harness.routeNativeElement as HTMLElement).querySelector('input[name=cantidad]') as HTMLInputElement;
    expect(cantidad.disabled).toBe(true);
    expect(texto()).toContain('entrada o ajuste');

    componente.guardar();
    const put = http.expectOne({ method: 'PUT', url: '/api/corchos/3' });
    expect(put.request.headers.get('If-Match')).toBe('4');
    put.flush({ ...CORCHO, version: 5 });
    http.expectOne(r => r.url === '/api/corchos').flush(pagina([CORCHO]));
  });

  it('eliminar un corcho en uso muestra el 409 encima del listado y no recarga', async () => {
    await componente.eliminar(3);
    http.expectOne({ method: 'DELETE', url: '/api/corchos/3' }).flush(
      { detail: "No se puede borrar el corcho 'Natural 45mm': está en uso (tareas pendientes: 1)" },
      { status: 409, statusText: 'Conflict' });
    harness.detectChanges();

    expect(texto()).toContain('está en uso (tareas pendientes: 1)');
  });

  it('un borrado correcto limpia el aviso y recarga el listado', async () => {
    componente.errorListado.set('aviso anterior');
    await componente.eliminar(3);
    http.expectOne({ method: 'DELETE', url: '/api/corchos/3' }).flush(null);
    http.expectOne(r => r.url === '/api/corchos').flush(pagina([]));

    expect(componente.errorListado()).toBeNull();
  });

  it('sin confirmar no borra nada', async () => {
    jest.spyOn(TestBed.inject(ConfirmacionService), 'pedir').mockResolvedValue(false);
    await componente.eliminar(3);
    http.expectNone({ method: 'DELETE' });
  });

  it('la ficha se abre en un <dialog> modal con el título como nombre accesible', () => {
    componente.openForm();
    harness.detectChanges();
    const dialog = (harness.routeNativeElement as HTMLElement).querySelector('dialog.ficha-modal') as HTMLDialogElement;
    expect(dialog).not.toBeNull();
    expect(dialog.hasAttribute('open')).toBe(true);
    const titulo = document.getElementById(dialog.getAttribute('aria-labelledby')!);
    expect(titulo?.textContent).toContain('Nuevo Corcho');
    expect(dialog.querySelector('.modal-close')?.getAttribute('aria-label')).toBe('Cerrar');
  });
});
