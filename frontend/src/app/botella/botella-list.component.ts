import { Component, OnInit, computed, signal, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { CommonModule } from '@angular/common';
import { SiAdminDirective } from '../auth/si-admin.directive';
import { RouterLink } from '@angular/router';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { editarDesdeUrl } from '../shared/editar-desde-url';
import { FichaModalComponent } from '../shared/ficha-modal.component';
import { ConfirmacionService } from '../shared/confirmacion.service';
import { CampoCodigoComponent } from '../shared/campo-codigo.component';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

interface Opcion { id: number; nombre: string; }
interface Etiqueta extends Opcion { posicion: 'DELANTERA' | 'TRASERA'; }

interface Botella {
  id: number; fechaEmbotellado: string | null; fechaParaVenta: string | null;
  cantidad: number; vinoId: number | null; tipoUvaId: number | null;
  tipoBarricaId: number | null; tipoCorchoId: number | null; tipoVinoId: number | null;
  tipoCanulaId: number | null; etiquetaDelanteraId: number | null; etiquetaTraseraId: number | null;
  codigoBarras: string | null; version: number | null;
}

@Component({
  selector: 'app-botella-list',
  standalone: true,
  imports: [CampoCodigoComponent, CampoValidadoDirective, FichaModalComponent, FormsModule, CommonModule, RouterLink, SiAdminDirective],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px">
        <h2>Botellas</h2>
        <div class="cabecera-acciones">
          <a *siAdmin class="btn btn-secondary" routerLink="/codigos" [queryParams]="{ tipo: 'botella' }">Imprimir códigos</a>
          <button *siAdmin class="btn btn-primary" (click)="openForm()">+ Nueva Botella</button>
        </div>
      </div>
      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }
      <div class="table-responsive"><table>
        <thead><tr><th>ID</th><th>Cantidad</th><th>F. Embotellado</th><th>F. Para Venta</th><th>Vino</th><th>Cód. Barras</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (b of items(); track b.id) {
            <tr>
              <td>#{{ b.id }}</td>
              <td>{{ b.cantidad }}</td>
              <td>{{ b.fechaEmbotellado ? (b.fechaEmbotellado | date:'short') : '-' }}</td>
              <td>{{ b.fechaParaVenta ?? '-' }}</td>
              <td>{{ nombreVino(b.vinoId) }}</td>
              <td><code>{{ b.codigoBarras ?? '-' }}</code></td>
              <td>
                <a *siAdmin class="btn btn-success btn-sm" [routerLink]="['/ventas']" [queryParams]="{ botellaId: b.id, nueva: 1 }"
                   [class.disabled]="b.cantidad < 1" style="margin-right:4px; text-decoration:none">Vender</a>
                <a class="btn btn-secondary btn-sm" [routerLink]="['/ventas']" [queryParams]="{ botellaId: b.id }"
                   style="margin-right:4px; text-decoration:none">Ventas</a>
                <a class="btn btn-secondary btn-sm" [routerLink]="['/trazabilidad']" [queryParams]="{ botellaId: b.id }" style="margin-right:4px; text-decoration:none">Trazabilidad</a>
                <a class="btn btn-secondary btn-sm" [routerLink]="['/movimientos']" [queryParams]="{ tipo: 'BOTELLA', entidadId: b.id }" style="margin-right:4px; text-decoration:none">Stock</a>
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
      <app-ficha-modal editaSoloAdmin (cerrar)="closeForm()">
        <h3>{{ editing() ? 'Editar' : 'Nueva' }} Botella</h3>
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-row">
            <div class="form-group"><label for="botella-cantidad">Cantidad *</label><input id="botella-cantidad" type="number" min="0" [(ngModel)]="form.cantidad" name="cantidad" required [disabled]="editing()">@if (editing()) { <small style="color:#888">El stock se cambia con una <a [routerLink]="['/movimientos']" [queryParams]="{ tipo: 'BOTELLA', entidadId: editId, accion: 'entrada' }" (click)="closeForm()">entrada o ajuste</a>, que queda en el historial.</small> }</div>
            <app-campo-codigo prefijo="botella" tipo="botella" [idActual]="editing() ? editId : null" [(codigo)]="form.codigoBarras" />
          </div>
          <div class="form-row">
            <div class="form-group"><label for="botella-vinoId">Vino</label>
              <select id="botella-vinoId" [(ngModel)]="form.vinoId" name="vinoId">
                <option [ngValue]="null">-</option>
                @for (v of vinos(); track v.id) { <option [ngValue]="v.id">{{ v.nombre }}</option> }
              </select>
            </div>
            <div class="form-group"><label for="botella-fechaParaVenta">F. Para Venta</label><input id="botella-fechaParaVenta" type="date" [(ngModel)]="form.fechaParaVenta" name="fechaParaVenta"></div>
          </div>
          <div class="form-row">
            <div class="form-group"><label for="botella-etiquetaDelanteraId">Etiqueta delantera</label>
              <select id="botella-etiquetaDelanteraId" [(ngModel)]="form.etiquetaDelanteraId" name="etiquetaDelanteraId">
                <option [ngValue]="null">-</option>
                @for (e of delanteras(); track e.id) { <option [ngValue]="e.id">{{ e.nombre }}</option> }
              </select>
            </div>
            <div class="form-group"><label for="botella-etiquetaTraseraId">Etiqueta trasera</label>
              <select id="botella-etiquetaTraseraId" [(ngModel)]="form.etiquetaTraseraId" name="etiquetaTraseraId">
                <option [ngValue]="null">-</option>
                @for (e of traseras(); track e.id) { <option [ngValue]="e.id">{{ e.nombre }}</option> }
              </select>
            </div>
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
export class BotellaListComponent implements OnInit {
  items = signal<Botella[]>([]);
  page = signal<Page<Botella> | null>(null);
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
  /** Vinos y etiquetas para los desplegables; antes se escribía el id a mano. */
  vinos = signal<Opcion[]>([]);
  private etiquetas = signal<Etiqueta[]>([]);
  delanteras = computed(() => this.etiquetas().filter(e => e.posicion === 'DELANTERA'));
  traseras = computed(() => this.etiquetas().filter(e => e.posicion === 'TRASERA'));
  form: any = this.emptyForm();

  private readonly confirmacion = inject(ConfirmacionService);
  constructor(private api: ApiService) {
    editarDesdeUrl<Botella>('botellas', b => this.openForm(b));
  }
  ngOnInit() {
    this.load(0);
    this.api.getPage<Opcion>('vinos', 0, 500).subscribe(p => this.vinos.set(p.content));
    this.api.getPage<Etiqueta>('etiquetas', 0, 500).subscribe(p => this.etiquetas.set(p.content));
  }

  nombreVino(id: number | null): string {
    if (id == null) return '-';
    return this.vinos().find(v => v.id === id)?.nombre ?? `#${id}`;
  }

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
      this.editing.set(true); this.editId = b.id; this.editVersion = b.version ?? null;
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
    if (this.guardando()) return;
    this.guardando.set(true);
    const obs = this.editing() ? this.api.put<Botella>(`botellas/${this.editId}`, this.form, this.editVersion) : this.api.post<Botella>('botellas', this.form);
    obs.pipe(finalize(() => this.guardando.set(false))).subscribe({ next: () => { this.closeForm(); this.load(this.currentPage()); }, error: err => this.errorForm.set(mensajeError(err, 'No se pudo guardar')) });
  }

  async eliminar(id: number) {
    if (!(await this.confirmacion.pedir('¿Eliminar esta botella? No se puede deshacer.', { aceptar: 'Eliminar', peligro: true }))) return;
    this.api.delete(`botellas/${id}`).subscribe({
      next: () => { this.errorListado.set(null); this.load(this.currentPage()); },
      error: err => this.errorListado.set(mensajeError(err, 'No se pudo eliminar')),
    });
  }
}
