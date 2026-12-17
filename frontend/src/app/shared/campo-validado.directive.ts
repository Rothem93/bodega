import { Directive, ElementRef, OnDestroy, OnInit, inject } from '@angular/core';

type Campo = HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement;

let siguiente = 0;

/** Texto del error según la restricción HTML que falla (required, min, max, step, minlength, type…). */
export function mensajeValidacion(campo: Campo): string {
  const v = campo.validity;
  if (v.valueMissing) return 'Campo obligatorio.';
  if (v.badInput) return campo.type === 'number' ? 'Escribe un número.' : 'Valor no válido.';
  if (v.rangeUnderflow) return `Como mínimo ${(campo as HTMLInputElement).min}.`;
  if (v.rangeOverflow) return `Como máximo ${(campo as HTMLInputElement).max}.`;
  if (v.stepMismatch) return 'Demasiados decimales.';
  if (v.tooShort) return `Como mínimo ${(campo as HTMLInputElement).minLength} caracteres.`;
  if (v.tooLong) return `Como máximo ${(campo as HTMLInputElement).maxLength} caracteres.`;
  if (v.typeMismatch || v.patternMismatch) return 'Formato no válido.';
  return campo.validationMessage;
}

/**
 * Error visible y accesible en cada campo con {@code ngModel}, a partir de la validación nativa del navegador
 * (los formularios llevan {@code ngNativeValidate}: al enviar, el navegador para el envío y enfoca el primer campo
 * inválido).
 *
 * El error aparece solo tras interactuar ({@code :user-invalid}: al salir del campo o al intentar enviar), con texto
 * además del color, {@code aria-invalid} y el mensaje enlazado por {@code aria-describedby} solo mientras es inválido.
 */
@Directive({ selector: 'input[ngModel], select[ngModel], textarea[ngModel]', standalone: true })
export class CampoValidadoDirective implements OnInit, OnDestroy {
  private readonly campo: Campo = inject(ElementRef).nativeElement;
  private mensaje: HTMLElement | null = null;
  /** Ya hubo un intento de envío con el campo inválido (por si el navegador no admite :user-invalid). */
  private enviado = false;
  private readonly eventos = ['blur', 'change', 'input', 'invalid'];
  private readonly actualizar = (e: Event) => {
    if (e.type === 'invalid') this.enviado = true;
    // Tras el evento: el navegador marca :user-invalid después de "invalid" y de salir del campo.
    setTimeout(() => this.pintar());
  };

  ngOnInit() {
    this.eventos.forEach(e => this.campo.addEventListener(e, this.actualizar));
  }

  ngOnDestroy() {
    this.eventos.forEach(e => this.campo.removeEventListener(e, this.actualizar));
    this.mensaje?.remove();
  }

  private invalido(): boolean {
    try {
      return this.campo.matches(':user-invalid');
    } catch {
      return this.enviado && !this.campo.validity.valid;
    }
  }

  private pintar() {
    if (!this.campo.isConnected) return;
    const describedBy = (this.campo.getAttribute('aria-describedby') ?? '').split(' ').filter(Boolean);
    if (this.invalido()) {
      if (!this.mensaje) {
        this.mensaje = document.createElement('small');
        this.mensaje.className = 'campo-error';
        this.mensaje.id = `${this.campo.id || 'campo'}-error-${++siguiente}`;
        // Al final del grupo del campo (fuera de filas flex como la de "Mostrar" contraseña); si no hay, detrás.
        const grupo = this.campo.closest('.form-group');
        if (grupo) grupo.append(this.mensaje);
        else this.campo.insertAdjacentElement('afterend', this.mensaje);
      }
      this.mensaje.textContent = `Error: ${mensajeValidacion(this.campo)}`;
      this.campo.setAttribute('aria-invalid', 'true');
      if (!describedBy.includes(this.mensaje.id)) describedBy.push(this.mensaje.id);
      this.campo.setAttribute('aria-describedby', describedBy.join(' '));
    } else {
      this.campo.removeAttribute('aria-invalid');
      if (this.mensaje) {
        const resto = describedBy.filter(id => id !== this.mensaje!.id);
        if (resto.length) this.campo.setAttribute('aria-describedby', resto.join(' '));
        else this.campo.removeAttribute('aria-describedby');
        this.mensaje.remove();
        this.mensaje = null;
      }
    }
  }
}
