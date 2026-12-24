import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { By } from '@angular/platform-browser';
import { CampoCodigoComponent } from './campo-codigo.component';
import { LectorCodigoComponent } from './lector-codigo.component';

describe('CampoCodigoComponent', () => {
  let http: HttpTestingController;

  function crear(idActual: number | null = null) {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])] });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(CampoCodigoComponent);
    fixture.componentRef.setInput('prefijo', 'corcho');
    fixture.componentRef.setInput('tipo', 'corcho');
    fixture.componentRef.setInput('idActual', idActual);
    fixture.detectChanges();
    const leer = (codigo: string) =>
      (fixture.debugElement.query(By.directive(LectorCodigoComponent)).componentInstance as LectorCodigoComponent).emitir(codigo);
    const texto = () => { fixture.detectChanges(); return (fixture.nativeElement as HTMLElement).textContent!; };
    return { fixture, leer, texto };
  }
  afterEach(() => http.verify());

  it('la lectura rellena el código; si está libre no avisa y no hay otro formulario dentro', () => {
    const { fixture, leer, texto } = crear();
    leer('841');
    http.expectOne('/api/escaneo/841').flush(null, { status: 404, statusText: 'Not Found' });
    expect(fixture.componentInstance.codigo()).toBe('841');
    expect(texto()).not.toContain('ya es de');
    expect(fixture.nativeElement.querySelector('form')).toBeNull();
  });

  it('avisa si el código ya es de otra ficha y ofrece darle entrada; al cambiarlo se quita', () => {
    const { fixture, leer, texto } = crear();
    leer('841');
    http.expectOne('/api/escaneo/841').flush({ tipo: 'corcho', id: 3, nombre: 'Natural 45', detalle: {} });
    expect(texto()).toContain('Este código ya es de Natural 45 (corcho)');
    expect(texto()).toContain('Dar entrada');
    fixture.componentInstance.escribir('842');
    expect(texto()).not.toContain('ya es de');
  });

  it('al editar, el código de la propia ficha no se considera repetido', () => {
    const { leer, texto } = crear(3);
    leer('841');
    http.expectOne('/api/escaneo/841').flush({ tipo: 'corcho', id: 3, nombre: 'Natural 45', detalle: {} });
    expect(texto()).not.toContain('ya es de');
  });
});
