import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { CommonModule } from '@angular/common';
import { SiAdminDirective } from '../auth/si-admin.directive';
import { RouterLink } from '@angular/router';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { editarDesdeUrl } from '../shared/editar-desde-url';
import { CatalogoOpcionesService } from '../shared/catalogo-opciones.service';
import { FichaModalComponent } from '../shared/ficha-modal.component';
import { ConfirmacionService } from '../shared/confirmacion.service';
import { CampoCodigoComponent } from '../shared/campo-codigo.component';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

interface MaterialAuxiliar {
  id: number; nombre: string; cantidad: number; umbralWarning: number | null;
  tipoMaterialAuxiliarId: number | null; codigoBarras: string | null; version: number | null;
}

@Component({
  selector: 'app-material-auxiliar-list',
  standalone: true,
  imports: [CampoCodigoComponent, CampoValidadoDirective, FichaModalComponent, FormsModule, CommonModule, RouterLink, SiAdminDirective],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px">
        <h2>Materiales Auxiliares</h2>
        <div class="cabecera-acciones">
          <a *siAdmin class="btn btn-secondary" routerLink="/codigos" [queryParams]="{ tipo: 'material_auxiliar' }">Imprimir códigos</a>
          <button *siAdmin class="btn btn-primary" (click)="openForm()">+ Nuevo Material</button>
        </div>
      </div>
      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }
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
                <a class="btn btn-secondary btn-sm" [routerLink]="['/movimientos']" [queryParams]="{ tipo: 'MATERIAL_AUXILIAR', entidadId: m.id }" style="margin-right:4px; text-decoration:none">Historial</a>
                <button *siAdmin class="btn btn-secondary btn-sm" (click)="openForm(m)">Editar</button>
                <button *siAdmin class="btn btn-danger btn-sm" (click)="eliminar(m.id)" style="margin-left:4px">Eliminar</button>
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
      <app-ficha-modal editaSoloAdmin (cerrar)="closeForm()">
        <h3>{{ editing() ? 'Editar' : 'Nuevo' }} Material Auxiliar</h3>
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-row">
            <div class="form-group"><label for="material-auxiliar-nombre">Nombre *</label><input id="material-auxiliar-nombre" [(ngModel)]="form.nombre" name="nombre" required></div>
            <app-campo-codigo prefijo="material-auxiliar" tipo="material_auxiliar" [idActual]="editing() ? editId : null" [(codigo)]="form.codigoBarras" />
          </div>
          <div class="form-row">
            <div class="form-group"><label for="material-auxiliar-cantidad">Cantidad *</label><input id="material-auxiliar-cantidad" type="number" min="0" [(ngModel)]="form.cantidad" name="cantidad" required [disabled]="editing()">@if (editing()) { <small style="color:#888">El stock se cambia con una <a [routerLink]="['/movimientos']" [queryParams]="{ tipo: 'MATERIAL_AUXILIAR', entidadId: editId, accion: 'entrada' }" (click)="closeForm()">entrada o ajuste</a>, que queda en el historial.</small> }</div>
            <div class="form-group"><label for="material-auxiliar-umbralWarning">Umbral Warning</label><input id="material-auxiliar-umbralWarning" type="number" min="0" [(ngModel)]="form.umbralWarning" name="umbralWarning"></div>
          </div>
          <div class="form-group"><label for="material-auxiliar-tipoMaterialAuxiliarId">Tipo</label>
            <select id="material-auxiliar-tipoMaterialAuxiliarId" [(ngModel)]="form.tipoMaterialAuxiliarId" name="tipoMaterialAuxiliarId">
              <option [ngValue]="null">-</option>
              @for (t of tipos(); track t.id) { <option [ngValue]="t.id">{{ t.nombre }}</option> }
            </select>
          </div>
          @if (errorForm()) { <div class="alert alert-error" role="alert">{{ errorForm() }}</div> }
          <div style="display:flex; gap:8px; margin-top:16px">
            <button type="submit" class="btn btn-primary" [disabled]="guardando()">{{ guardando() ? 'Guardando…' : 'Guardar' }}</button>
            <button type="button" class="btn btn-secondary" (click)="closeForm()">Cancelar</button>
          </div>
        </form>
      </app-ficha-modal>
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
  /** Error del backend al guardar (validación, código repetido...), mostrado en el formulario. */
  errorForm = signal<string | null>(null);
  /** Petición de guardar en marcha: el botón se bloquea para no enviarla dos veces. */
  guardando = signal(false);
  /** Error al eliminar desde el listado, como un 409 por estar en uso. */
  errorListado = signal<string | null>(null);
  editing = signal(false);
  editId = 0;
  /** Versión de la ficha al abrir el formulario: el backend da 409 si otra persona u operación la cambió entretanto. */
  editVersion: number | null = null;
  form = { nombre: '', cantidad: 0, umbralWarning: null as number | null, tipoMaterialAuxiliarId: null as number | null, codigoBarras: null as string | null };

  private readonly confirmacion = inject(ConfirmacionService);
  constructor(private api: ApiService) {
    editarDesdeUrl<MaterialAuxiliar>('materiales-auxiliares', m => this.openForm(m));
  }
  ngOnInit() { this.load(0); }

  load(page: number) {
    this.api.getPage<MaterialAuxiliar>('materiales-auxiliares', page).subscribe(p => { this.page.set(p); this.items.set(p.content); this.currentPage.set(p.number); });
  }

  openForm(m?: MaterialAuxiliar) {
    if (m) { this.editing.set(true); this.editId = m.id; this.editVersion = m.version ?? null; this.form = { nombre: m.nombre, cantidad: m.cantidad, umbralWarning: m.umbralWarning, tipoMaterialAuxiliarId: m.tipoMaterialAuxiliarId, codigoBarras: m.codigoBarras }; }
    else { this.editing.set(false); this.form = { nombre: '', cantidad: 0, umbralWarning: null, tipoMaterialAuxiliarId: null, codigoBarras: null }; }
    this.errorForm.set(null);
    this.showForm.set(true);
  }

  closeForm() { this.showForm.set(false); }

  guardar() {
    if (this.guardando()) return;
    this.guardando.set(true);
    const obs = this.editing() ? this.api.put<MaterialAuxiliar>(`materiales-auxiliares/${this.editId}`, this.form, this.editVersion) : this.api.post<MaterialAuxiliar>('materiales-auxiliares', this.form);
    obs.pipe(finalize(() => this.guardando.set(false))).subscribe({ next: () => { this.closeForm(); this.load(this.currentPage()); }, error: err => this.errorForm.set(mensajeError(err, 'No se pudo guardar')) });
  }

  async eliminar(id: number) {
    const nombre = this.items().find(x => x.id === id)?.nombre;
    const mensaje = `¿Eliminar el material${nombre ? ` «${nombre}»` : ''}? No se puede deshacer.`;
    if (!(await this.confirmacion.pedir(mensaje, { aceptar: 'Eliminar', peligro: true }))) return;
    this.api.delete(`materiales-auxiliares/${id}`).subscribe({
      next: () => { this.errorListado.set(null); this.load(this.currentPage()); },
      error: err => this.errorListado.set(mensajeError(err, 'No se pudo eliminar')),
    });
  }
}
