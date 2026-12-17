import { AfterViewInit, Directive, ElementRef, OnDestroy, inject } from '@angular/core';

const CAMPO = 'input:not([disabled]):not([type=hidden]), select:not([disabled]), textarea:not([disabled])';

/**
 * Abre como modal un {@code <dialog>} en cuanto se pinta (el componente lo muestra con {@code @if}): el navegador
 * lo pone en la capa superior, atrapa el foco, deja inerte la página y lo cierra con Esc o el gesto atrás.
 *
 * - Con ratón, el foco va al primer campo (en pantallas táctiles abriría el teclado).
 * - {@code closedby="any"} lo cierra al pulsar fuera; si el navegador no lo admite, se hace aquí con el clic.
 * - Al destruirse lo cierra antes, para que el navegador devuelva el foco al control que lo abrió.
 */
@Directive({ selector: 'dialog[appModal]', standalone: true })
export class ModalDirective implements AfterViewInit, OnDestroy {
  private readonly dialog: HTMLDialogElement = inject(ElementRef).nativeElement;
  private readonly clickFuera = (e: MouseEvent) => {
    const r = this.dialog.getBoundingClientRect();
    const fuera = e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom;
    if (e.target === this.dialog && fuera) this.dialog.close();
  };

  ngAfterViewInit() {
    const d = this.dialog;
    if (typeof d.showModal === 'function') {
      if (!d.open) d.showModal();
    } else {
      d.setAttribute('open', '');
    }
    if (d.getAttribute('closedby') === 'any' && !('closedBy' in HTMLDialogElement.prototype)) {
      d.addEventListener('click', this.clickFuera);
    }
    if (!d.querySelector('[autofocus]') && window.matchMedia?.('(pointer: fine)').matches) {
      d.querySelector<HTMLElement>(CAMPO)?.focus();
    }
  }

  ngOnDestroy() {
    this.dialog.removeEventListener('click', this.clickFuera);
    if (this.dialog.open && typeof this.dialog.close === 'function') this.dialog.close();
  }
}
