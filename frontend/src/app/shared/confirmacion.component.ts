import { Component, inject } from '@angular/core';
import { ConfirmacionService } from './confirmacion.service';
import { ModalDirective } from './modal.directive';

/** Muestra las peticiones de {@link ConfirmacionService}. Foco inicial en "Cancelar", para no borrar con un Enter. */
@Component({
  selector: 'app-confirmacion',
  standalone: true,
  imports: [ModalDirective],
  template: `
    @if (servicio.peticion(); as p) {
      <dialog appModal class="ficha-modal confirmacion" [attr.role]="p.soloAviso ? 'dialog' : 'alertdialog'"
              aria-labelledby="confirmacion-mensaje" (close)="p.responder(false)">
        <p id="confirmacion-mensaje">{{ p.mensaje }}</p>
        <div class="confirmacion-botones">
          @if (p.soloAviso) {
            <button type="button" class="btn btn-primary" autofocus (click)="p.responder(true)">{{ p.aceptar }}</button>
          } @else {
            <button type="button" class="btn btn-secondary" autofocus (click)="p.responder(false)">Cancelar</button>
            <button type="button" class="btn" [class.btn-danger]="p.peligro" [class.btn-primary]="!p.peligro"
                    (click)="p.responder(true)">{{ p.aceptar }}</button>
          }
        </div>
      </dialog>
    }
  `
})
export class ConfirmacionComponent {
  readonly servicio = inject(ConfirmacionService);
}
