import { Component, inject, input, model, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from './api.service';
import { CampoValidadoDirective } from './campo-validado.directive';
import { LectorCodigoComponent } from './lector-codigo.component';
import { NOMBRE_POR_TIPO } from './rutas';
import { esMaterial } from './stock';

/**
 * Campo "Código de Barras" de una ficha: se escribe o se lee con la cámara. Tras leerlo avisa si ya es de otra ficha,
 * sin esperar a guardar (el backend lo rechaza igualmente con 409).
 */
@Component({
  selector: 'app-campo-codigo',
  standalone: true,
  imports: [CampoValidadoDirective, FormsModule, LectorCodigoComponent, RouterLink],
  template: `
    <div class="form-group">
      <label [attr.for]="prefijo() + '-codigoBarras'">Código de Barras</label>
      <!-- Enter no envía la ficha: los lectores USB lo mandan al terminar de leer. -->
      <input [id]="prefijo() + '-codigoBarras'" [ngModel]="codigo()" (ngModelChange)="escribir($event)" name="codigoBarras"
             maxlength="255" autocomplete="off" autocapitalize="none" spellcheck="false"
             (keydown.enter)="$event.preventDefault(); comprobar()">
      <app-lector-codigo style="display:block; margin-top:8px" [prefijo]="prefijo()" soloCamara (leido)="leer($event)" />
      @if (repetido(); as r) {
        <div class="alert alert-error" role="alert" style="margin-top:8px">
          Este código ya es de {{ r.nombre }} ({{ nombreTipo(r.tipo) }}).
          @if (!idActual() && esMaterial(r.tipo)) {
            <a routerLink="/recepcion" [queryParams]="{ codigo: codigo() }">Dar entrada en lugar de crear otra ficha</a>
          }
        </div>
      }
    </div>
  `
})
export class CampoCodigoComponent {
  private readonly api = inject(ApiService);
  /** Prefijo de los ids de la pantalla. */
  readonly prefijo = input.required<string>();
  /** Tipo de la ficha, como lo devuelve el escaneo (`corcho`, `producto_enologico`…). */
  readonly tipo = input.required<string>();
  /** Id de la ficha que se edita; nulo al crear. */
  readonly idActual = input<number | null>(null);
  readonly codigo = model<string | null>(null);
  readonly repetido = signal<{ tipo: string; nombre: string } | null>(null);
  readonly esMaterial = esMaterial;

  nombreTipo(tipo: string): string { return (NOMBRE_POR_TIPO[tipo] ?? tipo).toLowerCase(); }

  escribir(codigo: string) {
    this.repetido.set(null);
    this.codigo.set(codigo);
  }

  leer(codigo: string) {
    this.escribir(codigo);
    this.comprobar();
  }

  comprobar() {
    const codigo = this.codigo()?.trim();
    if (!codigo) return;
    this.api.escanear(codigo).subscribe({
      next: r => {
        const esEsta = r.tipo === this.tipo() && r.id === this.idActual();
        if (!esEsta && this.codigo()?.trim() === codigo) this.repetido.set(r);
      },
      // 404: código libre. Con otro fallo no se avisa: lo comprobará el backend al guardar.
      error: () => {}
    });
  }
}
