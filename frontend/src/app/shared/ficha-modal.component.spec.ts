import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { FichaModalComponent } from './ficha-modal.component';

@Component({
  standalone: true,
  imports: [FichaModalComponent],
  template: `<app-ficha-modal editaSoloAdmin><h3>Corcho</h3><input id="nombre"></app-ficha-modal>`
})
class PruebaComponent {}

describe('FichaModalComponent', () => {
  // jsdom no implementa showModal.
  beforeAll(() => { HTMLDialogElement.prototype.showModal ??= function (this: HTMLDialogElement) { this.open = true; }; });
  afterEach(() => localStorage.clear());

  it.each([['OPERARIO', true], ['ADMIN', false]])('editaSoloAdmin con %s: campos deshabilitados = %s', (rol, soloLectura) => {
    localStorage.setItem('bodega_usuario', JSON.stringify({ username: 'x', nombre: null, rol }));
    TestBed.configureTestingModule({ providers: [provideHttpClient()] });
    const fixture = TestBed.createComponent(PruebaComponent);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('#nombre')!.matches(':disabled')).toBe(soloLectura);
    expect(el.textContent!.includes('Solo consulta')).toBe(soloLectura);
  });
});
