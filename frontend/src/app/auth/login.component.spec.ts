import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { LoginComponent } from './login.component';

/** El login dice por qué falla: credenciales, servidor inalcanzable u otro error del backend. */
describe('LoginComponent: mensajes de error', () => {
  let http: HttpTestingController;
  let componente: LoginComponent;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])] });
    http = TestBed.inject(HttpTestingController);
    componente = TestBed.createComponent(LoginComponent).componentInstance;
    componente.username = 'admin';
    componente.password = 'x';
  });

  afterEach(() => http.verify());

  it('401: credenciales inválidas', () => {
    componente.login();
    http.expectOne('/api/auth/login').flush({ detail: 'Credenciales inválidas' }, { status: 401, statusText: 'Unauthorized' });
    expect(componente.error).toBe('Credenciales inválidas');
    expect(componente.loading).toBe(false);
  });

  it('sin respuesta (status 0): no se puede conectar, con la pista del permiso de red local', () => {
    componente.login();
    http.expectOne('/api/auth/login').error(new ProgressEvent('error'));
    expect(componente.error).toContain('No se puede conectar con el servidor');
    expect(componente.error).toContain('red local');
  });

  it('otro error: el detalle del backend', () => {
    componente.login();
    http.expectOne('/api/auth/login').flush({ detail: 'Servicio en mantenimiento' }, { status: 503, statusText: 'Unavailable' });
    expect(componente.error).toBe('Servicio en mantenimiento');
  });
});
