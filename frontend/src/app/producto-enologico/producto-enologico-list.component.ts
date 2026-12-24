import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { CommonModule } from '@angular/common';
import { SiAdminDirective } from '../auth/si-admin.directive';
import { RouterLink } from '@angular/router';
import { UNIDADES_PRODUCTO, unidadProducto } from '../shared/stock';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { editarDesdeUrl } from '../shared/editar-desde-url';
import { CatalogoOpcionesService } from '../shared/catalogo-opciones.service';
import { FichaModalComponent } from '../shared/ficha-modal.component';
import { ConfirmacionService } from '../shared/confirmacion.service';
import { CampoCodigoComponent } from '../shared/campo-codigo.component';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

interface ProductoEnologico {
  id: number; nombre: string; cantidad: number; fechaCaducidad: string | null;
  umbralWarning: number | null; tipoProductoEnologicoId: number | null; codigoBarras: string | null; version: number | null;
  unidad: string;
}

@Component({
  selector: 'app-producto-enologico-list',
  standalone: true,
  imports: [CampoCodigoComponent, CampoValidadoDirective, FichaModalComponent, FormsModule, CommonModule, RouterLink, SiAdminDirective],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px">
        <h2>Productos Enológicos</h2>
        <div class="cabecera-acciones">
          <a *siAdmin class="btn btn-secondary" routerLink="/codigos" [queryParams]="{ tipo: 'producto_enologico' }">Imprimir códigos</a>
          <button *siAdmin class="btn btn-primary" (click)="openForm()">+ Nuevo Producto</button>
        </div>
      </div>
      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }
      <div class="table-responsive"><table>
        <thead><tr><th>Nombre</th><th>Tipo</th><th>Cantidad</th><th>Caducidad</th><th>Umbral</th><th>Cód. Barras</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (p of items(); track p.id) {
            <tr>
              <td>{{ p.nombre }}</td>
              <td>{{ catalogo.nombre('tipos-producto-enologico', p.tipoProductoEnologicoId) }}</td>
              <td [style.color]="p.umbralWarning && p.cantidad <= p.umbralWarning ? '#c62828' : ''">{{ p.cantidad }} {{ simbolo(p.unidad) }}</td>
              <td [style.color]="esCaducado(p.fechaCaducidad) ? '#c62828' : esProximoACaducar(p.fechaCaducidad) ? '#e65100' : ''">
                {{ p.fechaCaducidad ?? '-' }}
              </td>
              <td>{{ p.umbralWarning !== null ? p.umbralWarning + ' ' + simbolo(p.unidad) : '-' }}</td>
              <td><code>{{ p.codigoBarras ?? '-' }}</code></td>
              <td>
                <a class="btn btn-secondary btn-sm" [routerLink]="['/movimientos']" [queryParams]="{ tipo: 'PRODUCTO_ENOLOGICO', entidadId: p.id }" style="margin-right:4px; text-decoration:none">Historial</a>
                <button *siAdmin class="btn btn-secondary btn-sm" (click)="openForm(p)">Editar</button>
                <button *siAdmin class="btn btn-danger btn-sm" (click)="eliminar(p.id)" style="margin-left:4px">Eliminar</button>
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
        <h3>{{ editing() ? 'Editar' : 'Nuevo' }} Producto Enológico</h3>
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-row">
            <div class="form-group"><label for="producto-enologico-nombre">Nombre *</label><input id="producto-enologico-nombre" [(ngModel)]="form.nombre" name="nombre" required></div>
            <app-campo-codigo prefijo="producto-enologico" tipo="producto_enologico" [idActual]="editing() ? editId : null" [(codigo)]="form.codigoBarras" />
          </div>
          <div class="form-row">
            <div class="form-group"><label for="producto-enologico-unidad">Unidad *</label><select id="producto-enologico-unidad" [(ngModel)]="form.unidad" name="unidad" required>@for (u of unidades; track u.valor) { <option [ngValue]="u.valor">{{ u.nombre }} ({{ u.simbolo }})</option> }</select><small style="color:#888">Los tratamientos dosifican en {{ base(form.unidad) }}/hL.</small></div>
            <div class="form-group"><label for="producto-enologico-cantidad">Cantidad ({{ simbolo(form.unidad) }}) *</label><input id="producto-enologico-cantidad" type="number" min="0" step="0.001" [(ngModel)]="form.cantidad" name="cantidad" required [disabled]="editing()">@if (editing()) { <small style="color:#888">El stock se cambia con una <a [routerLink]="['/movimientos']" [queryParams]="{ tipo: 'PRODUCTO_ENOLOGICO', entidadId: editId, accion: 'entrada' }" (click)="closeForm()">entrada o ajuste</a>, que queda en el historial.</small> }</div>
            <div class="form-group"><label for="producto-enologico-umbralWarning">Umbral de aviso ({{ simbolo(form.unidad) }})</label><input id="producto-enologico-umbralWarning" type="number" min="0" step="0.001" [(ngModel)]="form.umbralWarning" name="umbralWarning"></div>
          </div>
          <div class="form-row">
            <div class="form-group"><label for="producto-enologico-fechaCaducidad">Fecha Caducidad</label><input id="producto-enologico-fechaCaducidad" type="date" [(ngModel)]="form.fechaCaducidad" name="fechaCaducidad"></div>
          </div>
          <div class="form-group"><label for="producto-enologico-tipoProductoEnologicoId">Tipo</label>
            <select id="producto-enologico-tipoProductoEnologicoId" [(ngModel)]="form.tipoProductoEnologicoId" name="tipoProductoEnologicoId">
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
export class ProductoEnologicoListComponent implements OnInit {
  readonly catalogo = inject(CatalogoOpcionesService);
  readonly tipos = this.catalogo.opciones('tipos-producto-enologico');
  items = signal<ProductoEnologico[]>([]);
  page = signal<Page<ProductoEnologico> | null>(null);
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
  form = { nombre: '', cantidad: 0, fechaCaducidad: null as string | null, umbralWarning: null as number | null, tipoProductoEnologicoId: null as number | null, codigoBarras: null as string | null, unidad: 'UNIDAD' as string };
  readonly unidades = UNIDADES_PRODUCTO;
  simbolo(u: string | null | undefined): string { return unidadProducto(u).simbolo; }
  base(u: string | null | undefined): string { return unidadProducto(u).base; }

  private readonly confirmacion = inject(ConfirmacionService);
  constructor(private api: ApiService) {
    editarDesdeUrl<ProductoEnologico>('productos-enologicos', p => this.openForm(p));
  }
  ngOnInit() { this.load(0); }

  load(page: number) {
    this.api.getPage<ProductoEnologico>('productos-enologicos', page).subscribe(p => { this.page.set(p); this.items.set(p.content); this.currentPage.set(p.number); });
  }

  openForm(p?: ProductoEnologico) {
    if (p) { this.editing.set(true); this.editId = p.id; this.editVersion = p.version ?? null; this.form = { nombre: p.nombre, cantidad: p.cantidad, fechaCaducidad: p.fechaCaducidad, umbralWarning: p.umbralWarning, tipoProductoEnologicoId: p.tipoProductoEnologicoId, codigoBarras: p.codigoBarras, unidad: p.unidad }; }
    else { this.editing.set(false); this.form = { nombre: '', cantidad: 0, fechaCaducidad: null, umbralWarning: null, tipoProductoEnologicoId: null, codigoBarras: null, unidad: 'UNIDAD' }; }
    this.errorForm.set(null);
    this.showForm.set(true);
  }

  closeForm() { this.showForm.set(false); }

  guardar() {
    if (this.guardando()) return;
    this.guardando.set(true);
    const obs = this.editing() ? this.api.put<ProductoEnologico>(`productos-enologicos/${this.editId}`, this.form, this.editVersion) : this.api.post<ProductoEnologico>('productos-enologicos', this.form);
    obs.pipe(finalize(() => this.guardando.set(false))).subscribe({ next: () => { this.closeForm(); this.load(this.currentPage()); }, error: err => this.errorForm.set(mensajeError(err, 'No se pudo guardar')) });
  }

  async eliminar(id: number) {
    const nombre = this.items().find(x => x.id === id)?.nombre;
    const mensaje = `¿Eliminar el producto${nombre ? ` «${nombre}»` : ''}? No se puede deshacer.`;
    if (!(await this.confirmacion.pedir(mensaje, { aceptar: 'Eliminar', peligro: true }))) return;
    this.api.delete(`productos-enologicos/${id}`).subscribe({
      next: () => { this.errorListado.set(null); this.load(this.currentPage()); },
      error: err => this.errorListado.set(mensajeError(err, 'No se pudo eliminar')),
    });
  }

  esCaducado(fecha: string | null): boolean {
    if (!fecha) return false;
    return new Date(fecha) < new Date();
  }

  esProximoACaducar(fecha: string | null): boolean {
    if (!fecha) return false;
    const d = new Date(fecha);
    const hoy = new Date();
    const limite = new Date();
    limite.setDate(limite.getDate() + 30);
    return d >= hoy && d <= limite;
  }
}
