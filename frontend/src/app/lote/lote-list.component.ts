import { Component, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { ApiService, Page } from '../shared/api.service';
import { editarDesdeUrl } from '../shared/editar-desde-url';

interface Lote {
  id: number; codigo: string; anoCosecha: number; vinedo: string | null;
  variedad: string | null; observaciones: string | null; codigoBarras: string | null;
}

@Component({
  selector: 'app-lote-list',
  standalone: true,
  imports: [FormsModule, CommonModule],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px">
        <h2>Lotes</h2>
        <button class="btn btn-primary" (click)="openForm()">+ Nuevo Lote</button>
      </div>
      <div class="table-responsive"><table>
        <thead><tr><th>Código</th><th>Año Cosecha</th><th>Viñedo</th><th>Variedad</th><th>Cód. Barras</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (l of items(); track l.id) {
            <tr>
              <td><strong>{{ l.codigo }}</strong></td>
              <td>{{ l.anoCosecha }}</td>
              <td>{{ l.vinedo ?? '-' }}</td>
              <td>{{ l.variedad ?? '-' }}</td>
              <td><code>{{ l.codigoBarras ?? '-' }}</code></td>
              <td>
                <button class="btn btn-secondary btn-sm" (click)="openForm(l)">Editar</button>
                <button class="btn btn-danger btn-sm" (click)="eliminar(l.id)" style="margin-left:4px">Eliminar</button>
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
            <h3>{{ editing() ? 'Editar' : 'Nuevo' }} Lote</h3>
            <button class="modal-close" (click)="closeForm()">&times;</button>
          </div>
          <form (ngSubmit)="guardar()">
            <div class="form-row">
              <div class="form-group"><label>Código *</label><input [(ngModel)]="form.codigo" name="codigo" required></div>
              <div class="form-group"><label>Código de Barras</label><input [(ngModel)]="form.codigoBarras" name="codigoBarras"></div>
            </div>
            <div class="form-row">
              <div class="form-group"><label>Año Cosecha *</label><input type="number" [(ngModel)]="form.anoCosecha" name="anoCosecha" required></div>
              <div class="form-group"><label>Viñedo</label><input [(ngModel)]="form.vinedo" name="vinedo"></div>
            </div>
            <div class="form-row">
              <div class="form-group"><label>Variedad</label><input [(ngModel)]="form.variedad" name="variedad"></div>
            </div>
            <div class="form-group"><label>Observaciones</label><textarea [(ngModel)]="form.observaciones" name="observaciones" rows="2"></textarea></div>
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
export class LoteListComponent implements OnInit {
  items = signal<Lote[]>([]);
  page = signal<Page<Lote> | null>(null);
  currentPage = signal(0);
  showForm = signal(false);
  editing = signal(false);
  editId = 0;
  form = { codigo: '', anoCosecha: new Date().getFullYear(), vinedo: null as string | null, variedad: null as string | null, observaciones: null as string | null, codigoBarras: null as string | null };

  constructor(private api: ApiService) {
    editarDesdeUrl<Lote>('lotes', l => this.openForm(l));
  }
  ngOnInit() { this.load(0); }

  load(page: number) {
    this.api.getPage<Lote>('lotes', page).subscribe(p => { this.page.set(p); this.items.set(p.content); this.currentPage.set(p.number); });
  }

  openForm(l?: Lote) {
    if (l) { this.editing.set(true); this.editId = l.id; this.form = { codigo: l.codigo, anoCosecha: l.anoCosecha, vinedo: l.vinedo, variedad: l.variedad, observaciones: l.observaciones, codigoBarras: l.codigoBarras }; }
    else { this.editing.set(false); this.form = { codigo: '', anoCosecha: new Date().getFullYear(), vinedo: null, variedad: null, observaciones: null, codigoBarras: null }; }
    this.showForm.set(true);
  }

  closeForm() { this.showForm.set(false); }

  guardar() {
    const obs = this.editing() ? this.api.put<Lote>(`lotes/${this.editId}`, this.form) : this.api.post<Lote>('lotes', this.form);
    obs.subscribe(() => { this.closeForm(); this.load(this.currentPage()); });
  }

  eliminar(id: number) { if (confirm('Eliminar?')) this.api.delete(`lotes/${id}`).subscribe(() => this.load(this.currentPage())); }
}
