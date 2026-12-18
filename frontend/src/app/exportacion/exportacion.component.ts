import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, mensajeError } from '../shared/api.service';
import { TIPOS_STOCK, TipoStock } from '../shared/stock';

type Exportacion = 'existencias' | 'movimientos' | 'ventas';

@Component({
  selector: 'app-exportacion',
  standalone: true,
  imports: [FormsModule],
  template: `
    <div class="card">
      <h2>Exportar datos</h2>
      <p class="ayuda">Ficheros CSV que se abren directamente en Excel (separados por punto y coma y con coma decimal).</p>
      @if (aviso()) { <div class="alert alert-success" role="status">{{ aviso() }}</div> }
      @if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }
    </div>

    <section class="card" aria-labelledby="exportar-existencias">
      <h3 id="exportar-existencias">Existencias</h3>
      <p class="ayuda">Lo que hay ahora de cada recipiente, botella y material, con su umbral de aviso, el vino de cada recipiente y la caducidad de los productos.</p>
      <button type="button" class="btn btn-primary" (click)="exportar('existencias')" [disabled]="ocupado() !== null">
        {{ ocupado() === 'existencias' ? 'Generando…' : 'Descargar existencias' }}
      </button>
    </section>

    <section class="card" aria-labelledby="exportar-movimientos">
      <h3 id="exportar-movimientos">Movimientos de stock</h3>
      <div class="form-row" style="grid-template-columns: repeat(3, 1fr)">
        <div class="form-group"><label for="exportar-tipo">Tipo</label>
          <select id="exportar-tipo" [(ngModel)]="tipo">
            <option [ngValue]="null">Todos</option>
            @for (t of tipos; track t.tipo) { <option [ngValue]="t.tipo">{{ t.nombre }}</option> }
          </select>
        </div>
        <div class="form-group"><label for="exportar-mov-desde">Desde</label><input id="exportar-mov-desde" type="date" [(ngModel)]="movDesde" [max]="movHasta"></div>
        <div class="form-group"><label for="exportar-mov-hasta">Hasta</label><input id="exportar-mov-hasta" type="date" [(ngModel)]="movHasta" [min]="movDesde"></div>
      </div>
      <button type="button" class="btn btn-primary" (click)="exportar('movimientos')" [disabled]="ocupado() !== null">
        {{ ocupado() === 'movimientos' ? 'Generando…' : 'Descargar movimientos' }}
      </button>
    </section>

    <section class="card" aria-labelledby="exportar-ventas">
      <h3 id="exportar-ventas">Ventas</h3>
      <div class="form-row" style="grid-template-columns: repeat(2, 1fr)">
        <div class="form-group"><label for="exportar-venta-desde">Desde</label><input id="exportar-venta-desde" type="date" [(ngModel)]="ventaDesde" [max]="ventaHasta"></div>
        <div class="form-group"><label for="exportar-venta-hasta">Hasta</label><input id="exportar-venta-hasta" type="date" [(ngModel)]="ventaHasta" [min]="ventaDesde"></div>
      </div>
      <button type="button" class="btn btn-primary" (click)="exportar('ventas')" [disabled]="ocupado() !== null">
        {{ ocupado() === 'ventas' ? 'Generando…' : 'Descargar ventas' }}
      </button>
    </section>
  `,
  styles: [`.ayuda { color: #666; font-size: 14px; }`]
})
export class ExportacionComponent {
  readonly tipos = TIPOS_STOCK;
  readonly ocupado = signal<Exportacion | null>(null);
  readonly aviso = signal<string | null>(null);
  readonly error = signal<string | null>(null);

  tipo: TipoStock | null = null;
  movDesde = '';
  movHasta = '';
  ventaDesde = '';
  ventaHasta = '';

  private readonly api = inject(ApiService);

  exportar(que: Exportacion) {
    const filtros = que === 'movimientos' ? { tipo: this.tipo, desde: this.movDesde, hasta: this.movHasta }
      : que === 'ventas' ? { desde: this.ventaDesde, hasta: this.ventaHasta } : {};
    this.ocupado.set(que);
    this.aviso.set(null);
    this.error.set(null);
    this.api.descargar(`exportar/${que}`, filtros, `${que}.csv`).subscribe({
      next: () => { this.ocupado.set(null); this.aviso.set('Fichero descargado.'); },
      error: err => { this.ocupado.set(null); this.error.set(mensajeError(err, 'No se pudo generar el fichero')); },
    });
  }
}
