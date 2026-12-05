import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { ApiService, Page } from '../shared/api.service';
import { editarDesdeUrl } from '../shared/editar-desde-url';
import { CatalogoOpcionesService } from '../shared/catalogo-opciones.service';

interface MaterialAuxiliar {
  id: number; nombre: string; cantidad: number; umbralWarning: number | null;
  tipoMaterialAuxiliarId: number | null; codigoBarras: string | null;
}

@Component({
  selector: 'app-material-auxiliar-list',
  standalone: true,
  imports: [FormsModule, CommonModule],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px">
        <h2>Materiales Auxiliares</h2>
        <button class="btn btn-primary" (click)="openForm()">+ Nuevo Material</button>
      </div>
      <div class="table-responsive"><table>
        <thead><tr><th>Nombre</th><th>Tipo</th><th>Cantidad</th><th>Umbral</th><th>Cód. Barras</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (m of items(); track m.id) {
            <tr>
              <td>{{ m.nombre }}</td>
              <td>{{ catalogo.nombre('tipos-material-auxiliar', m.tipoMaterialAuxiliarId) }}</td>
              <td [style.color]="m.umbralWarning && m.cantidad <= m.umbralWarning ? '#c62828' : ''">{{ m.cantidad }}</td>
              <td>{{ m.umbralWarning ?? '-' }}</td>
              <td><code>{{ m.codigoBarras ?? '-' }}</code></td>
              <td>
                <button class="btn btn-secondary btn-sm" (click)="openForm(m)">Editar</button>
                <button class="btn btn-danger btn-sm" (click)="eliminar(m.id)" style="margin-left:4px">Eliminar</button>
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
            <h3>{{ editing() ? 'Editar' : 'Nuevo' }} Material Auxiliar</h3>
            <button class="modal-close" (click)="closeForm()">&times;</button>
          </div>
          <form (ngSubmit)="guardar()">
            <div class="form-row">
              <div class="form-group"><label>Nombre *</label><input [(ngModel)]="form.nombre" name="nombre" required></div>
              <div class="form-group"><label>Código de Barras</label><input [(ngModel)]="form.codigoBarras" name="codigoBarras"></div>
            </div>
            <div class="form-row">
              <div class="form-group"><label>Cantidad *</label><input type="number" [(ngModel)]="form.cantidad" name="cantidad" required></div>
              <div class="form-group"><label>Umbral Warning</label><input type="number" [(ngModel)]="form.umbralWarning" name="umbralWarning"></div>
            </div>
            <div class="form-group"><label>Tipo</label>
              <select [(ngModel)]="form.tipoMaterialAuxiliarId" name="tipoMaterialAuxiliarId">
                <option [ngValue]="null">-</option>
                @for (t of tipos(); track t.id) { <option [ngValue]="t.id">{{ t.nombre }}</option> }
              </select>
            </div>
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
export class MaterialAuxiliarListComponent implements OnInit {
  readonly catalogo = inject(CatalogoOpcionesService);
  readonly tipos = this.catalogo.opciones('tipos-material-auxiliar');
  items = signal<MaterialAuxiliar[]>([]);
  page = signal<Page<MaterialAuxiliar> | null>(null);
  currentPage = signal(0);
  showForm = signal(false);
  editing = signal(false);
  editId = 0;
  form = { nombre: '', cantidad: 0, umbralWarning: null as number | null, tipoMaterialAuxiliarId: null as number | null, codigoBarras: null as string | null };

  constructor(private api: ApiService) {
    editarDesdeUrl<MaterialAuxiliar>('materiales-auxiliares', m => this.openForm(m));
  }
  ngOnInit() { this.load(0); }

  load(page: number) {
    this.api.getPage<MaterialAuxiliar>('materiales-auxiliares', page).subscribe(p => { this.page.set(p); this.items.set(p.content); this.currentPage.set(p.number); });
  }

  openForm(m?: MaterialAuxiliar) {
    if (m) { this.editing.set(true); this.editId = m.id; this.form = { nombre: m.nombre, cantidad: m.cantidad, umbralWarning: m.umbralWarning, tipoMaterialAuxiliarId: m.tipoMaterialAuxiliarId, codigoBarras: m.codigoBarras }; }
    else { this.editing.set(false); this.form = { nombre: '', cantidad: 0, umbralWarning: null, tipoMaterialAuxiliarId: null, codigoBarras: null }; }
    this.showForm.set(true);
  }

  closeForm() { this.showForm.set(false); }

  guardar() {
    const obs = this.editing() ? this.api.put<MaterialAuxiliar>(`materiales-auxiliares/${this.editId}`, this.form) : this.api.post<MaterialAuxiliar>('materiales-auxiliares', this.form);
    obs.subscribe(() => { this.closeForm(); this.load(this.currentPage()); });
  }

  eliminar(id: number) { if (confirm('Eliminar?')) this.api.delete(`materiales-auxiliares/${id}`).subscribe(() => this.load(this.currentPage())); }
}
