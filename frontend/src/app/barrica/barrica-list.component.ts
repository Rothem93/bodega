import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { SiAdminDirective } from '../auth/si-admin.directive';
import { RouterLink } from '@angular/router';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { editarDesdeUrl } from '../shared/editar-desde-url';
import { CatalogoOpcionesService } from '../shared/catalogo-opciones.service';
import { FichaModalComponent } from '../shared/ficha-modal.component';
import { ConfirmacionService } from '../shared/confirmacion.service';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

interface Barrica {
  id: number; nombre: string; capacidad: number; cantidad: number;
  fechaLlenado: string | null; fechaVaciado: string | null;
  graduacion: number | null; umbralWarning: number | null;
  tipoBarricaId: number | null; vinoId: number | null; codigoBarras: string | null; version: number | null;
}
interface Vino { id: number; nombre: string; }
type BarricaForm = Omit<Barrica, 'id' | 'version'>;

const FORM_VACIO: BarricaForm = {
  nombre: '', capacidad: 0, cantidad: 0, fechaLlenado: null, fechaVaciado: null,
  graduacion: null, umbralWarning: null, tipoBarricaId: null, vinoId: null, codigoBarras: null
};

@Component({
  selector: 'app-barrica-list',
  standalone: true,
  imports: [CampoValidadoDirective, FichaModalComponent, FormsModule, CommonModule, RouterLink, SiAdminDirective],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px">
        <h2>Barricas</h2>
        <div class="cabecera-acciones">
          <a class="btn btn-secondary" routerLink="/codigos" [queryParams]="{ tipo: 'barrica' }">Imprimir códigos</a>
          <button *siAdmin class="btn btn-primary" (click)="openForm()">+ Nueva Barrica</button>
        </div>
      </div>

      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }
      <div class="table-responsive"><table>
        <thead>
          <tr>
            <th>Nombre</th><th>Tipo</th><th>Vino</th><th>Capacidad</th><th>Cantidad</th><th>Graduación</th>
            <th>Cód. Barras</th><th>Acciones</th>
          </tr>
        </thead>
        <tbody>
          @for (b of items(); track b.id) {
            <tr>
              <td>{{ b.nombre }}</td>
              <td>{{ catalogo.nombre('tipos-barrica', b.tipoBarricaId) }}</td>
              <td>{{ nombreVino(b.vinoId) }}</td>
              <td>{{ b.capacidad }}L</td>
              <td [style.color]="b.umbralWarning && b.cantidad <= b.umbralWarning ? '#c62828' : ''">
                {{ b.cantidad }}L
              </td>
              <td>{{ b.graduacion ?? '-' }}</td>
              <td><code>{{ b.codigoBarras ?? '-' }}</code></td>
              <td>
                <a class="btn btn-secondary btn-sm" [routerLink]="['/movimientos']" [queryParams]="{ tipo: 'BARRICA', entidadId: b.id }" style="margin-right:4px; text-decoration:none">Historial</a>
                <button *siAdmin class="btn btn-secondary btn-sm" (click)="openForm(b)">Editar</button>
                <button *siAdmin class="btn btn-danger btn-sm" (click)="eliminar(b.id)" style="margin-left:4px">Eliminar</button>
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
      <app-ficha-modal (cerrar)="closeForm()">
        <h3>{{ editing() ? 'Editar' : 'Nueva' }} Barrica</h3>
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-row">
            <div class="form-group">
              <label for="barrica-nombre">Nombre *</label>
              <input id="barrica-nombre" [(ngModel)]="form.nombre" name="nombre" required>
            </div>
            <div class="form-group">
              <label for="barrica-codigoBarras">Código de Barras</label>
              <input id="barrica-codigoBarras" [(ngModel)]="form.codigoBarras" name="codigoBarras">
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label for="barrica-capacidad">Capacidad (L) *</label>
              <input id="barrica-capacidad" type="number" min="0" step="any" [(ngModel)]="form.capacidad" name="capacidad" required>
            </div>
            <div class="form-group">
              <label for="barrica-cantidad">Cantidad (L) *</label>
              <input id="barrica-cantidad" type="number" min="0" step="any" [(ngModel)]="form.cantidad" name="cantidad" required [disabled]="editing()">@if (editing()) { <small style="color:#888">El stock se cambia con una <a [routerLink]="['/movimientos']" [queryParams]="{ tipo: 'BARRICA', entidadId: editId, accion: 'ajuste' }" (click)="closeForm()">tarea o un ajuste</a>, que queda en el historial.</small> }
            </div>
          </div>
          <div class="form-group"><label for="barrica-tipoBarricaId">Tipo</label>
            <select id="barrica-tipoBarricaId" [(ngModel)]="form.tipoBarricaId" name="tipoBarricaId">
              <option [ngValue]="null">-</option>
              @for (t of tipos(); track t.id) { <option [ngValue]="t.id">{{ t.nombre }}</option> }
            </select>
          </div>
          <!-- El vino lo fijan las tareas de llenado y lo borran el vaciado y la limpieza; aquí se puede corregir. -->
          <div class="form-group">
            <label for="barrica-vinoId">Vino que contiene</label>
            <select id="barrica-vinoId" [(ngModel)]="form.vinoId" name="vinoId">
              <option [ngValue]="null">- Vacía -</option>
              @for (v of vinos(); track v.id) { <option [ngValue]="v.id">{{ v.nombre }}</option> }
            </select>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label for="barrica-graduacion">Graduación</label>
              <input id="barrica-graduacion" type="number" min="0" step="any" [(ngModel)]="form.graduacion" name="graduacion">
            </div>
            <div class="form-group">
              <label for="barrica-umbralWarning">Umbral Warning</label>
              <input id="barrica-umbralWarning" type="number" min="0" step="any" [(ngModel)]="form.umbralWarning" name="umbralWarning">
            </div>
          </div>
          @if (errorForm()) { <div class="alert alert-error" role="alert">{{ errorForm() }}</div> }
          <div style="display:flex; gap:8px; margin-top:16px">
            <button type="submit" class="btn btn-primary">Guardar</button>
            <button type="button" class="btn btn-secondary" (click)="closeForm()">Cancelar</button>
          </div>
        </form>
      </app-ficha-modal>
    }
  `
})
export class BarricaListComponent implements OnInit {
  readonly catalogo = inject(CatalogoOpcionesService);
  readonly tipos = this.catalogo.opciones('tipos-barrica');
  items = signal<Barrica[]>([]);
  page = signal<Page<Barrica> | null>(null);
  currentPage = signal(0);
  showForm = signal(false);
  /** Error del backend al guardar (validación, código repetido...), mostrado en el formulario. */
  errorForm = signal<string | null>(null);
  /** Error al eliminar desde el listado, como un 409 por estar en uso. */
  errorListado = signal<string | null>(null);
  editing = signal(false);
  editId = 0;
  /** Versión de la ficha al abrir el formulario: el backend da 409 si otra persona u operación la cambió entretanto. */
  editVersion: number | null = null;
  form: BarricaForm = { ...FORM_VACIO };
  vinos = signal<Vino[]>([]);

  private readonly confirmacion = inject(ConfirmacionService);
  constructor(private api: ApiService) {
    editarDesdeUrl<Barrica>('barricas', b => this.openForm(b));
  }

  ngOnInit() {
    this.load(0);
    this.api.getPage<Vino>('vinos', 0, 500).subscribe(p => this.vinos.set(p.content));
  }

  nombreVino(id: number | null): string {
    return this.vinos().find(v => v.id === id)?.nombre ?? '-';
  }

  load(page: number) {
    this.api.getPage<Barrica>('barricas', page).subscribe(p => {
      this.page.set(p);
      this.items.set(p.content);
      this.currentPage.set(p.number);
    });
  }

  openForm(b?: Barrica) {
    // Al editar se conservan las fechas de llenado y vaciado; antes se enviaban a null y se perdían.
    if (b) { const { id, version, ...datos } = b; this.editing.set(true); this.editId = id; this.editVersion = version ?? null; this.form = { ...datos }; }
    else { this.editing.set(false); this.form = { ...FORM_VACIO }; }
    this.errorForm.set(null);
    this.showForm.set(true);
  }

  closeForm() { this.showForm.set(false); }

  guardar() {
    const obs = this.editing()
      ? this.api.put<Barrica>(`barricas/${this.editId}`, this.form, this.editVersion)
      : this.api.post<Barrica>('barricas', this.form);
    obs.subscribe({
      next: () => { this.closeForm(); this.load(this.currentPage()); },
      error: err => this.errorForm.set(mensajeError(err, 'No se pudo guardar')),
    });
  }

  async eliminar(id: number) {
    const nombre = this.items().find(x => x.id === id)?.nombre;
    const mensaje = `¿Eliminar la barrica${nombre ? ` «${nombre}»` : ''}? No se puede deshacer.`;
    if (!(await this.confirmacion.pedir(mensaje, { aceptar: 'Eliminar', peligro: true }))) return;
    this.api.delete(`barricas/${id}`).subscribe({
      next: () => { this.errorListado.set(null); this.load(this.currentPage()); },
      error: err => this.errorListado.set(mensajeError(err, 'No se pudo eliminar')),
    });
  }
}
