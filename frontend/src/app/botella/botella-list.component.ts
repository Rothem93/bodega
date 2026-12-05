import { Component, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { editarDesdeUrl } from '../shared/editar-desde-url';

interface Botella {
  id: number; fechaEmbotellado: string | null; fechaParaVenta: string | null;
  cantidad: number; vinoId: number | null; tipoUvaId: number | null;
  tipoBarricaId: number | null; tipoCorchoId: number | null; tipoVinoId: number | null;
  tipoCanulaId: number | null; etiquetaDelanteraId: number | null; etiquetaTraseraId: number | null;
  codigoBarras: string | null;
}

@Component({
  selector: 'app-botella-list',
  standalone: true,
  imports: [FormsModule, CommonModule, RouterLink],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px">
        <h2>Botellas</h2>
        <button class="btn btn-primary" (click)="openForm()">+ Nueva Botella</button>
      </div>
      @if (errorListado()) { <div class="alert alert-error">{{ errorListado() }}</div> }
      <div class="table-responsive"><table>
        <thead><tr><th>ID</th><th>Cantidad</th><th>F. Embotellado</th><th>F. Para Venta</th><th>Vino ID</th><th>Cód. Barras</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (b of items(); track b.id) {
            <tr>
              <td>#{{ b.id }}</td>
              <td>{{ b.cantidad }}</td>
              <td>{{ b.fechaEmbotellado ? (b.fechaEmbotellado | date:'short') : '-' }}</td>
              <td>{{ b.fechaParaVenta ?? '-' }}</td>
              <td>{{ b.vinoId ?? '-' }}</td>
              <td><code>{{ b.codigoBarras ?? '-' }}</code></td>
              <td>
                <a class="btn btn-success btn-sm" [routerLink]="['/ventas']" [queryParams]="{ botellaId: b.id, nueva: 1 }"
                   [class.disabled]="b.cantidad < 1" style="margin-right:4px; text-decoration:none">Vender</a>
                <a class="btn btn-secondary btn-sm" [routerLink]="['/ventas']" [queryParams]="{ botellaId: b.id }"
                   style="margin-right:4px; text-decoration:none">Ventas</a>
                <button class="btn btn-secondary btn-sm" (click)="openForm(b)">Editar</button>
                <button class="btn btn-danger btn-sm" (click)="eliminar(b.id)" style="margin-left:4px">Eliminar</button>
              </td>
            </tr>
          }
        </tbody>
      </table></div>
      @if (page() && page()!.totalPages > 1) {
        <div style="display:flex; justify-content:center; gap:8px; margin-top:16px">
          <button class="btn btn-secondary btn-sm" [disabled]="currentPage() === 0" (click)="load(currentPage() - 1)">Anterior</button>
          <span style="padding:4px 8px">{{ currentPage() + 1 }} / {{ page()!.totalPages }}</span>
          <button class="btn btn-secondary btn-sm" [disabled]="currentPage() >= page()!.totalPages - 1" (click)="load(currentPage() + 1)">Siguiente</button>
        </div>
      }
    </div>

    @if (showForm()) {
      <div class="modal-overlay" (click)="closeForm()">
        <div class="modal-content" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <h3>{{ editing() ? 'Editar' : 'Nueva' }} Botella</h3>
            <button class="modal-close" (click)="closeForm()">&times;</button>
          </div>
          <form (ngSubmit)="guardar()">
            <div class="form-row">
              <div class="form-group"><label>Cantidad *</label><input type="number" [(ngModel)]="form.cantidad" name="cantidad" required></div>
              <div class="form-group"><label>Código de Barras</label><input [(ngModel)]="form.codigoBarras" name="codigoBarras"></div>
            </div>
            <div class="form-row">
              <div class="form-group"><label>Vino ID</label><input type="number" [(ngModel)]="form.vinoId" name="vinoId"></div>
              <div class="form-group"><label>F. Para Venta</label><input type="date" [(ngModel)]="form.fechaParaVenta" name="fechaParaVenta"></div>
            </div>
            <div class="form-row">
              <div class="form-group"><label>Etiqueta Delantera ID</label><input type="number" [(ngModel)]="form.etiquetaDelanteraId" name="etiquetaDelanteraId"></div>
              <div class="form-group"><label>Etiqueta Trasera ID</label><input type="number" [(ngModel)]="form.etiquetaTraseraId" name="etiquetaTraseraId"></div>
            </div>
            @if (errorForm()) { <div class="alert alert-error">{{ errorForm() }}</div> }
            <div style="display:flex; gap:8px; margin-top:16px">
              <button type="submit" class="btn btn-primary">Guardar</button>
              <button type="button" class="btn btn-secondary" (click)="closeForm()">Cancelar</button>
            </div>
          </form>
        </div>
      </div>
    }
  `
})
export class BotellaListComponent implements OnInit {
  items = signal<Botella[]>([]);
  page = signal<Page<Botella> | null>(null);
  currentPage = signal(0);
  showForm = signal(false);
  /** Error del backend al guardar (validación, código repetido...), mostrado en el formulario. */
  errorForm = signal<string | null>(null);
  /** Error al eliminar desde el listado, como un 409 por estar en uso. */
  errorListado = signal<string | null>(null);
  editing = signal(false);
  editId = 0;
  form: any = this.emptyForm();

  constructor(private api: ApiService) {
    editarDesdeUrl<Botella>('botellas', b => this.openForm(b));
  }
  ngOnInit() { this.load(0); }

  emptyForm() {
    return { cantidad: 0, vinoId: null, etiquetaDelanteraId: null, etiquetaTraseraId: null,
      fechaParaVenta: null, fechaEmbotellado: null, tipoUvaId: null, tipoBarricaId: null,
      tipoCorchoId: null, tipoVinoId: null, tipoCanulaId: null, codigoBarras: null };
  }

  load(page: number) {
    this.api.getPage<Botella>('botellas', page).subscribe(p => { this.page.set(p); this.items.set(p.content); this.currentPage.set(p.number); });
  }

  openForm(b?: Botella) {
    if (b) {
      this.editing.set(true); this.editId = b.id;
      this.form = { cantidad: b.cantidad, vinoId: b.vinoId, etiquetaDelanteraId: b.etiquetaDelanteraId,
        etiquetaTraseraId: b.etiquetaTraseraId, fechaParaVenta: b.fechaParaVenta,
        fechaEmbotellado: b.fechaEmbotellado, tipoUvaId: b.tipoUvaId, tipoBarricaId: b.tipoBarricaId,
        tipoCorchoId: b.tipoCorchoId, tipoVinoId: b.tipoVinoId,
        tipoCanulaId: b.tipoCanulaId, codigoBarras: b.codigoBarras };
    } else {
      this.editing.set(false); this.form = this.emptyForm();
    }
    this.errorForm.set(null);
    this.showForm.set(true);
  }

  closeForm() { this.showForm.set(false); }

  guardar() {
    const obs = this.editing() ? this.api.put<Botella>(`botellas/${this.editId}`, this.form) : this.api.post<Botella>('botellas', this.form);
    obs.subscribe({ next: () => { this.closeForm(); this.load(this.currentPage()); }, error: err => this.errorForm.set(mensajeError(err, 'No se pudo guardar')) });
  }

  eliminar(id: number) {
    if (!confirm('Eliminar?')) return;
    this.api.delete(`botellas/${id}`).subscribe({
      next: () => { this.errorListado.set(null); this.load(this.currentPage()); },
      error: err => this.errorListado.set(mensajeError(err, 'No se pudo eliminar')),
    });
  }
}
