import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from './auth.service';
import { authInterceptor } from './auth.interceptor';
import { SiAdminDirective } from './si-admin.directive';

@Component({
  standalone: true,
  imports: [SiAdminDirective],
  template: `<button *siAdmin id="borrar">Eliminar</button><span id="siempre">Ver</span>`
})
class PruebaComponent {}

describe('Sesión y roles', () => {
  let http: HttpTestingController;
  let auth: AuthService;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting(), provideRouter([])]
    });
    http = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
  });

  afterEach(() => http.verify());

  function entrar(rol: 'ADMIN' | 'OPERARIO') {
    auth.login('ana', 'clave').subscribe();
    http.expectOne('/api/auth/login').flush({ token: 't-1', username: 'ana', nombre: 'Ana', rol });
  }

  it('el login guarda el token y el rol, y salir los borra', () => {
    entrar('OPERARIO');
    expect(auth.isLoggedIn()).toBe(true);
    expect(auth.esAdmin()).toBe(false);
    expect(JSON.parse(localStorage.getItem('bodega_usuario')!)).toEqual({ username: 'ana', nombre: 'Ana', rol: 'OPERARIO' });

    auth.logout();
    expect(auth.isLoggedIn()).toBe(false);
    expect(localStorage.getItem('bodega_usuario')).toBeNull();
  });

  it('un 401 con sesión abierta cierra la sesión y lleva al login avisando', () => {
    entrar('ADMIN');
    const router = TestBed.inject(Router);
    const navegar = jest.spyOn(router, 'navigate').mockResolvedValue(true);

    TestBed.inject(HttpClient).get('/api/vinos').subscribe({ error: () => {} });
    const peticion = http.expectOne('/api/vinos');
    expect(peticion.request.headers.get('Authorization')).toBe('Bearer t-1');
    peticion.flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(auth.isLoggedIn()).toBe(false);
    expect(navegar).toHaveBeenCalledWith(['/login'], { queryParams: { caducada: 1 } });
  });

  it('un 401 del propio login no cierra nada ni redirige', () => {
    const navegar = jest.spyOn(TestBed.inject(Router), 'navigate');
    auth.login('ana', 'mala').subscribe({ error: () => {} });
    http.expectOne('/api/auth/login').flush({ detail: 'Credenciales inválidas' }, { status: 401, statusText: 'Unauthorized' });
    expect(navegar).not.toHaveBeenCalled();
  });

  it('*siAdmin enseña las acciones solo a administradores y reacciona al cambio de rol', () => {
    entrar('OPERARIO');
    const fixture = TestBed.createComponent(PruebaComponent);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('#borrar')).toBeNull();
    expect(el.querySelector('#siempre')).not.toBeNull();

    auth.refrescarUsuario();
    http.expectOne('/api/auth/yo').flush({ username: 'ana', nombre: 'Ana', rol: 'ADMIN' });
    fixture.detectChanges();
    expect(el.querySelector('#borrar')).not.toBeNull();
  });
});
