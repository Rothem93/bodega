import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { EmbotellarComponent } from './embotellar.component';

describe('EmbotellarComponent: doble pulsación', () => {
  let http: HttpTestingController;
  let componente: EmbotellarComponent;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])] });
    http = TestBed.inject(HttpTestingController);
    componente = TestBed.createComponent(EmbotellarComponent).componentInstance;
    Object.assign(componente, {
      vinoSeleccionado: 7, barricaSeleccionada: { barrica: { id: 1 } }, tamanoSeleccionado: { litrosPorBotella: 0.75 },
      corchoId: 1, canulaId: 2, etiquetaDelanteraId: 3, etiquetaTraseraId: 4, cantidadBotellas: 10, fechaProgramada: '2030-01-01T10:00',
    });
    componente.maxEfectivo.set(100);
  });
  afterEach(() => http.verify());

  it('embotella una sola vez y no deja programar mientras tanto', () => {
    componente.embotellar();
    componente.embotellar();
    componente.programar();
    http.expectOne('/api/acciones/embotellar').flush({ detail: 'Stock insuficiente' }, { status: 409, statusText: 'Conflict' });
    expect(componente.enviando()).toBeNull();
    expect(componente.puedeEmbotellar()).toBe(true);
  });

  it('tras programar se vacía la selección: otra pulsación no lo programa de nuevo', () => {
    componente.programar();
    componente.programar();
    http.expectOne('/api/tareas').flush({ cantidadBotellas: 10, fechaProgramada: '2030-01-01T10:00:00' });
    expect(componente.programada()?.cantidadBotellas).toBe(10);
    expect(componente.puedeEmbotellar()).toBe(false);
  });
});
