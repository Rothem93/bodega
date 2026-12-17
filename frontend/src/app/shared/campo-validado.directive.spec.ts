import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { CampoValidadoDirective, mensajeValidacion } from './campo-validado.directive';

@Component({
  standalone: true,
  imports: [FormsModule, CampoValidadoDirective],
  template: `
    <form ngNativeValidate>
      <label for="nombre">Nombre *</label>
      <input id="nombre" [(ngModel)]="nombre" name="nombre" required aria-describedby="ayuda">
      <small id="ayuda">Como aparece en la etiqueta</small>
    </form>
  `
})
class FormularioPrueba {
  nombre = '';
}

describe('CampoValidadoDirective', () => {
  let campo: HTMLInputElement;
  let form: HTMLFormElement;
  const esperar = () => new Promise(r => setTimeout(r));

  beforeEach(() => {
    const fixture = TestBed.createComponent(FormularioPrueba);
    fixture.detectChanges();
    form = fixture.nativeElement.querySelector('form');
    campo = fixture.nativeElement.querySelector('input');
  });

  it('con ngNativeValidate Angular no pone novalidate: valida el navegador', () => {
    expect(form.hasAttribute('novalidate')).toBe(false);
  });

  it('sin interacción no marca nada', async () => {
    campo.dispatchEvent(new Event('blur'));
    await esperar();
    expect(campo.hasAttribute('aria-invalid')).toBe(false);
    expect(form.querySelector('.campo-error')).toBeNull();
  });

  it('al intentar enviar muestra el error con texto, aria-invalid y aria-describedby', async () => {
    campo.dispatchEvent(new Event('invalid'));
    await esperar();

    const error = form.querySelector('.campo-error') as HTMLElement;
    expect(error.textContent).toBe('Error: Campo obligatorio.');
    expect(campo.getAttribute('aria-invalid')).toBe('true');
    expect(campo.getAttribute('aria-describedby')).toBe(`ayuda ${error.id}`);
  });

  it('al corregirlo quita el error y deja la ayuda que ya tenía', async () => {
    campo.dispatchEvent(new Event('invalid'));
    await esperar();
    campo.value = 'Natural';
    campo.dispatchEvent(new Event('input'));
    await esperar();

    expect(form.querySelector('.campo-error')).toBeNull();
    expect(campo.hasAttribute('aria-invalid')).toBe(false);
    expect(campo.getAttribute('aria-describedby')).toBe('ayuda');
  });

  it('describe cada restricción en español', () => {
    const numero = document.createElement('input');
    numero.type = 'number';
    numero.min = '1';
    numero.value = '0';
    expect(mensajeValidacion(numero)).toBe('Como mínimo 1.');
  });
});
