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

interface Etiqueta {
  id: number; nombre: string; cantidad: number; umbralWarning: number | null;
  posicion: 'DELANTERA' | 'TRASERA'; tipoEtiquetaId: number | null; codigoBarras: string | null; version: number | null;
}

@Component({
  selector: 'app-etiqueta-list',
  standalone: true,
  imports: [CampoCodigoComponent, CampoValidadoDirective, FichaModalComponent, FormsModule, CommonModule, RouterLink, SiAdminDirective],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px">
        <h2>Etiquetas</h2>
        <div class="cabecera-acciones">
          <a *siAdmin class="btn btn-secondary" routerLink="/codigos" [queryParams]="{ tipo: 'etiqueta' }">Imprimir códigos</a>
          <button *siAdmin class="btn btn-primary" (click)="openForm()">+ Nueva Etiqueta</button>
        </div>
      </div>
      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }
      <div class="table-responsive"><table>
        <thead><tr><th>Nombre</th><th>Tipo</th><th>Posición</th><th>Cantidad</th><th>Umbral</th><th>Cód. Barras</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (e of items(); track e.id) {
            <tr>
              <td>{{ e.nombre }}</td>
              <td>{{ catalogo.nombre('tipos-etiqueta', e.tipoEtiquetaId) }}</td>
              <td>{{ e.posicion }}</td>
              <td [style.color]="e.umbralWarning && e.cantidad <= e.umbralWarning ? '#c62828' : ''">{{ e.cantidad }}</td>
              <td>{{ e.umbralWarning ?? '-' }}</td>
              <td><code>{{ e.codigoBarras ?? '-' }}</code></td>
              <td>
                <a class="btn btn-secondary btn-sm" [routerLink]="['/movimientos']" [queryParams]="{ tipo: 'ETIQUETA', entidadId: e.id }" style="margin-right:4px; text-decoration:none">Historial</a>
                <button *siAdmin class="btn btn-secondary btn-sm" (click)="openForm(e)">Editar</button>
                <button *siAdmin class="btn btn-danger btn-sm" (click)="eliminar(e.id)" style="margin-left:4px">Eliminar</button>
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
        <h3>{{ editing() ? 'Editar' : 'Nueva' }} Etiqueta</h3>
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-row">
            <div class="form-group"><label for="etiqueta-nombre">Nombre *</label><input id="etiqueta-nombre" [(ngModel)]="form.nombre" name="nombre" required></div>
            <app-campo-codigo prefijo="etiqueta" tipo="etiqueta" [idActual]="editing() ? editId : null" [(codigo)]="form.codigoBarras" />
          </div>
          <div class="form-row">
            <div class="form-group"><label for="etiqueta-cantidad">Cantidad *</label><input id="etiqueta-cantidad" type="number" min="0" [(ngModel)]="form.cantidad" name="cantidad" required [disabled]="editing()">@if (editing()) { <small style="color:#888">El stock se cambia con una <a [routerLink]="['/movimientos']" [queryParams]="{ tipo: 'ETIQUETA', entidadId: editId, accion: 'entrada' }" (click)="closeForm()">entrada o ajuste</a>, que queda en el historial.</small> }</div>
            <div class="form-group"><label for="etiqueta-umbralWarning">Umbral Warning</label><input id="etiqueta-umbralWarning" type="number" min="0" [(ngModel)]="form.umbralWarning" name="umbralWarning"></div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label for="etiqueta-posicion">Posición *</label>
              <select id="etiqueta-posicion" [(ngModel)]="form.posicion" name="posicion" required>
                <option value="DELANTERA">Delantera</option>
                <option value="TRASERA">Trasera</option>
              </select>
            </div>
          </div>
          <div class="form-group"><label for="etiqueta-tipoEtiquetaId">Tipo</label>
            <select id="etiqueta-tipoEtiquetaId" [(ngModel)]="form.tipoEtiquetaId" name="tipoEtiquetaId">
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
export class EtiquetaListComponent implements OnInit {
  readonly catalogo = inject(CatalogoOpcionesService);
  readonly tipos = this.catalogo.opciones('tipos-etiqueta');
  items = signal<Etiqueta[]>([]);
  page = signal<Page<Etiqueta> | null>(null);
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
  form = { nombre: '', cantidad: 0, umbralWarning: null as number | null, posicion: 'DELANTERA' as string, tipoEtiquetaId: null as number | null, codigoBarras: null as string | null };

  private readonly confirmacion = inject(ConfirmacionService);
  constructor(private api: ApiService) {
    editarDesdeUrl<Etiqueta>('etiquetas', e => this.openForm(e));
  }
  ngOnInit() { this.load(0); }

  load(page: number) {
    this.api.getPage<Etiqueta>('etiquetas', page).subscribe(p => { this.page.set(p); this.items.set(p.content); this.currentPage.set(p.number); });
  }

  openForm(e?: Etiqueta) {
    if (e) { this.editing.set(true); this.editId = e.id; this.editVersion = e.version ?? null; this.form = { nombre: e.nombre, cantidad: e.cantidad, umbralWarning: e.umbralWarning, posicion: e.posicion, tipoEtiquetaId: e.tipoEtiquetaId, codigoBarras: e.codigoBarras }; }
    else { this.editing.set(false); this.form = { nombre: '', cantidad: 0, umbralWarning: null, posicion: 'DELANTERA', tipoEtiquetaId: null, codigoBarras: null }; }
    this.errorForm.set(null);
    this.showForm.set(true);
  }

  closeForm() { this.showForm.set(false); }

  guardar() {
    if (this.guardando()) return;
    this.guardando.set(true);
    const obs = this.editing() ? this.api.put<Etiqueta>(`etiquetas/${this.editId}`, this.form, this.editVersion) : this.api.post<Etiqueta>('etiquetas', this.form);
    obs.pipe(finalize(() => this.guardando.set(false))).subscribe({ next: () => { this.closeForm(); this.load(this.currentPage()); }, error: err => this.errorForm.set(mensajeError(err, 'No se pudo guardar')) });
  }

  async eliminar(id: number) {
    const nombre = this.items().find(x => x.id === id)?.nombre;
    const mensaje = `¿Eliminar la etiqueta${nombre ? ` «${nombre}»` : ''}? No se puede deshacer.`;
    if (!(await this.confirmacion.pedir(mensaje, { aceptar: 'Eliminar', peligro: true }))) return;
    this.api.delete(`etiquetas/${id}`).subscribe({
      next: () => { this.errorListado.set(null); this.load(this.currentPage()); },
      error: err => this.errorListado.set(mensajeError(err, 'No se pudo eliminar')),
    });
  }
}
