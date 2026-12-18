import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../auth/auth.service';
import { GuiaService } from './guia.service';

describe('GuiaService', () => {
  const usuario = signal<{ username: string } | null>({ username: 'ana' });

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: { usuario, esAdmin: () => false } }],
    });
  });

  it('ofrece el recorrido una vez por usuario y recuerda que se descartó', () => {
    const guia = TestBed.inject(GuiaService);
    expect(guia.pendiente()).toBe(true);
    guia.descartar();
    expect(guia.pendiente()).toBe(false);

    usuario.set({ username: 'luis' });
    expect(guia.pendiente()).toBe(true);
    usuario.set({ username: 'ana' });
    expect(guia.pendiente()).toBe(false);
  });

  it('un valor estropeado en el almacenamiento no rompe la aplicación', () => {
    localStorage.setItem('bodega.guia.vista', '{no es json');
    expect(TestBed.inject(GuiaService).pendiente()).toBe(true);
  });
});
