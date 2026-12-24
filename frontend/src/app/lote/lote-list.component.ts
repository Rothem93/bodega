import { Component, OnInit, signal, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { SiAdminDirective } from '../auth/si-admin.directive';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { editarDesdeUrl } from '../shared/editar-desde-url';
import { FichaModalComponent } from '../shared/ficha-modal.component';
import { ConfirmacionService } from '../shared/confirmacion.service';
import { CampoCodigoComponent } from '../shared/campo-codigo.component';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

interface Lote {
  id: number; codigo: string; anoCosecha: number; vinedo: string | null;
  variedad: string | null; observaciones: string | null; codigoBarras: string | null;
}

@Component({
  selector: 'app-lote-list',
  standalone: true,
  imports: [CampoCodigoComponent, CampoValidadoDirective, FichaModalComponent, FormsModule, CommonModule, RouterLink, SiAdminDirective],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px">
        <h2>Lotes</h2>
        <div class="cabecera-acciones">
          <a *siAdmin class="btn btn-secondary" routerLink="/codigos" [queryParams]="{ tipo: 'lote' }">Imprimir códigos</a>
          <button *siAdmin class="btn btn-primary" (click)="openForm()">+ Nuevo Lote</button>
        </div>
      </div>
      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }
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
                <button *siAdmin class="btn btn-secondary btn-sm" (click)="openForm(l)">Editar</button>
                <button *siAdmin class="btn btn-danger btn-sm" (click)="eliminar(l.id)" style="margin-left:4px">Eliminar</button>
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
        <h3>{{ editing() ? 'Editar' : 'Nuevo' }} Lote</h3>
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-row">
            <div class="form-group"><label for="lote-codigo">Código *</label><input id="lote-codigo" [(ngModel)]="form.codigo" name="codigo" required></div>
            <app-campo-codigo prefijo="lote" tipo="lote" [idActual]="editing() ? editId : null" [(codigo)]="form.codigoBarras" />
          </div>
          <div class="form-row">
            <div class="form-group"><label for="lote-anoCosecha">Año Cosecha *</label><input id="lote-anoCosecha" type="number" [(ngModel)]="form.anoCosecha" name="anoCosecha" required></div>
            <div class="form-group"><label for="lote-vinedo">Viñedo</label><input id="lote-vinedo" [(ngModel)]="form.vinedo" name="vinedo"></div>
          </div>
          <div class="form-row">
            <div class="form-group"><label for="lote-variedad">Variedad</label><input id="lote-variedad" [(ngModel)]="form.variedad" name="variedad"></div>
          </div>
          <div class="form-group"><label for="lote-observaciones">Observaciones</label><textarea id="lote-observaciones" [(ngModel)]="form.observaciones" name="observaciones" rows="2"></textarea></div>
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
export class LoteListComponent implements OnInit {
  items = signal<Lote[]>([]);
  page = signal<Page<Lote> | null>(null);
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
  form = { codigo: '', anoCosecha: new Date().getFullYear(), vinedo: null as string | null, variedad: null as string | null, observaciones: null as string | null, codigoBarras: null as string | null };

  private readonly confirmacion = inject(ConfirmacionService);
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
    this.errorForm.set(null);
    this.showForm.set(true);
  }

  closeForm() { this.showForm.set(false); }

  guardar() {
    if (this.guardando()) return;
    this.guardando.set(true);
    const obs = this.editing() ? this.api.put<Lote>(`lotes/${this.editId}`, this.form) : this.api.post<Lote>('lotes', this.form);
    obs.pipe(finalize(() => this.guardando.set(false))).subscribe({ next: () => { this.closeForm(); this.load(this.currentPage()); }, error: err => this.errorForm.set(mensajeError(err, 'No se pudo guardar')) });
  }

  async eliminar(id: number) {
    const nombre = this.items().find(x => x.id === id)?.codigo;
    const mensaje = `¿Eliminar el lote${nombre ? ` «${nombre}»` : ''}? No se puede deshacer.`;
    if (!(await this.confirmacion.pedir(mensaje, { aceptar: 'Eliminar', peligro: true }))) return;
    this.api.delete(`lotes/${id}`).subscribe({
      next: () => { this.errorListado.set(null); this.load(this.currentPage()); },
      error: err => this.errorListado.set(mensajeError(err, 'No se pudo eliminar')),
    });
  }
}
