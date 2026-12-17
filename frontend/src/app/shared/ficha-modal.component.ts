import { Component, output } from '@angular/core';
import { ModalDirective } from './modal.directive';

let nextId = 0;

/**
 * Ventana modal de la ficha (formulario) de un listado. El padre la muestra con {@code @if}, proyecta un
 * {@code <h3>} como título (también nombre accesible del diálogo) y el formulario, y la quita al recibir
 * {@code cerrar}: Esc, gesto atrás o botón de cerrar. Pulsar fuera no la cierra, para no perder lo escrito.
 */
@Component({
  selector: 'app-ficha-modal',
  standalone: true,
  imports: [ModalDirective],
  template: `
    <dialog appModal class="ficha-modal" closedby="closerequest" [attr.aria-labelledby]="tituloId" (close)="cerrar.emit()">
      <div class="modal-header">
        <div class="modal-titulo" [id]="tituloId"><ng-content select="h3" /></div>
        <button type="button" class="modal-close" aria-label="Cerrar" (click)="cerrar.emit()">&times;</button>
      </div>
      <ng-content />
    </dialog>
  `
})
export class FichaModalComponent {
  readonly cerrar = output<void>();
  readonly tituloId = `ficha-modal-titulo-${++nextId}`;
}
