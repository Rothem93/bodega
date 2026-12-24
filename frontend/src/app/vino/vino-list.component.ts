import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { SiAdminDirective } from '../auth/si-admin.directive';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { editarDesdeUrl } from '../shared/editar-desde-url';
import { CatalogoOpcionesService, Opcion } from '../shared/catalogo-opciones.service';
import { FichaModalComponent } from '../shared/ficha-modal.component';
import { ConfirmacionService } from '../shared/confirmacion.service';
import { CampoCodigoComponent } from '../shared/campo-codigo.component';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

interface Vino {
  id: number; nombre: string; descripcion: string | null; coste: number;
  tipoUvaId: number | null; tipoVinoId: number | null; loteId: number | null;
  codigoBarras: string | null;
  mesesCrianza: number | null;
}
interface Lote { id: number; codigo: string; anoCosecha: number; }

type VinoForm = Omit<Vino, 'id'>;

const FORM_VACIO: VinoForm = {
  nombre: '', descripcion: null, coste: 0,
  tipoUvaId: null, tipoVinoId: null, loteId: null, codigoBarras: null, mesesCrianza: null
};

@Component({
  selector: 'app-vino-list',
  standalone: true,
  imports: [CampoCodigoComponent, CampoValidadoDirective, FichaModalComponent, FormsModule, CommonModule, RouterLink, SiAdminDirective],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px">
        <h2>Vinos</h2>
        <div class="cabecera-acciones">
          <a *siAdmin class="btn btn-secondary" routerLink="/codigos" [queryParams]="{ tipo: 'vino' }">Imprimir códigos</a>
          <button *siAdmin class="btn btn-primary" (click)="openForm()">+ Nuevo Vino</button>
        </div>
      </div>
      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }
      <div class="table-responsive"><table>
        <thead><tr><th>Nombre</th><th>Descripción</th><th>Uva</th><th>Tipo</th><th>Lote</th><th>Coste</th><th>Cód. Barras</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (v of items(); track v.id) {
            <tr>
              <td>{{ v.nombre }}</td>
              <td>{{ v.descripcion ?? '-' }}</td>
              <td>{{ nombreDe(tiposUva(), v.tipoUvaId) }}</td>
              <td>{{ nombreDe(tiposVino(), v.tipoVinoId) }}</td>
              <td>{{ codigoLote(v.loteId) }}</td>
              <td>{{ v.coste | number:'1.2-2' }}</td>
              <td><code>{{ v.codigoBarras ?? '-' }}</code></td>
              <td>
                <button *siAdmin class="btn btn-secondary btn-sm" (click)="openForm(v)">Editar</button>
                <button *siAdmin class="btn btn-danger btn-sm" (click)="eliminar(v.id)" style="margin-left:4px">Eliminar</button>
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
        <h3>{{ editing() ? 'Editar' : 'Nuevo' }} Vino</h3>
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-row">
            <div class="form-group"><label for="vino-nombre">Nombre *</label><input id="vino-nombre" [(ngModel)]="form.nombre" name="nombre" required></div>
            <app-campo-codigo prefijo="vino" tipo="vino" [idActual]="editing() ? editId : null" [(codigo)]="form.codigoBarras" />
          </div>
          <div class="form-group"><label for="vino-descripcion">Descripción</label><textarea id="vino-descripcion" [(ngModel)]="form.descripcion" name="descripcion" rows="2"></textarea></div>
          <!-- Las barricas en las que está el vino se indican en cada barrica (las fija el llenado). -->
          <div class="form-row">
            <div class="form-group"><label for="vino-coste">Coste *</label><input id="vino-coste" type="number" min="0" step="0.01" [(ngModel)]="form.coste" name="coste" required></div>
            <div class="form-group"><label for="vino-mesesCrianza">Meses de crianza</label>
              <input id="vino-mesesCrianza" type="number" min="1" max="240" step="1" [(ngModel)]="form.mesesCrianza" name="mesesCrianza" aria-describedby="vino-mesesCrianza-ayuda">
              <small id="vino-mesesCrianza-ayuda" style="color:#666">El inicio avisa cuando sus recipientes los cumplen desde que se llenaron.</small>
            </div>
          </div>
          <!-- Tipo de uva y de vino se copian a las botellas al embotellar; el lote da la trazabilidad. -->
          <div class="form-row">
            <div class="form-group"><label for="vino-tipoUvaId">Tipo de uva</label>
              <select id="vino-tipoUvaId" [(ngModel)]="form.tipoUvaId" name="tipoUvaId">
                <option [ngValue]="null">-</option>
                @for (t of tiposUva(); track t.id) { <option [ngValue]="t.id">{{ t.nombre }}</option> }
              </select>
            </div>
            <div class="form-group"><label for="vino-tipoVinoId">Tipo de vino</label>
              <select id="vino-tipoVinoId" [(ngModel)]="form.tipoVinoId" name="tipoVinoId">
                <option [ngValue]="null">-</option>
                @for (t of tiposVino(); track t.id) { <option [ngValue]="t.id">{{ t.nombre }}</option> }
              </select>
            </div>
          </div>
          <div class="form-group"><label for="vino-loteId">Lote de cosecha</label>
            <select id="vino-loteId" [(ngModel)]="form.loteId" name="loteId">
              <option [ngValue]="null">-</option>
              @for (l of lotes(); track l.id) { <option [ngValue]="l.id">{{ l.codigo }} ({{ l.anoCosecha }})</option> }
            </select>
          </div>
          @if (editing()) {
            <p style="margin:12px 0 0; font-size:13px"><a routerLink="/trazabilidad" [queryParams]="{ vinoId: editId }" (click)="closeForm()">Historial del vino (trasiegos, tratamientos, análisis, embotellados)</a></p>
          }
          @if (composicion().length) {
            <section aria-labelledby="vino-composicion-titulo" class="composicion">
              <h4 id="vino-composicion-titulo">Composición (coupage)</h4>
              <ul>
                @for (c of composicion(); track c.vinoId) {
                  <li><span>{{ c.nombre }}</span><span>{{ c.litros }} L · {{ c.porcentaje }} %</span></li>
                }
              </ul>
            </section>
          }
          @if (errorForm()) { <div class="alert alert-error" role="alert">{{ errorForm() }}</div> }
          <div style="display:flex; gap:8px; margin-top:16px">
            <button type="submit" class="btn btn-primary" [disabled]="guardando()">{{ guardando() ? 'Guardando…' : 'Guardar' }}</button>
            <button type="button" class="btn btn-secondary" (click)="closeForm()">Cancelar</button>
          </div>
        </form>
      </app-ficha-modal>
    }
  `,
  styles: [`
    .composicion { margin-top: 12px; padding: 8px 12px; border: 1px solid #e0e0e0; border-radius: 6px; }
    .composicion h4 { margin: 0 0 6px; font-size: 14px; }
    .composicion ul { list-style: none; margin: 0; padding: 0; }
    .composicion li { display: flex; justify-content: space-between; gap: 12px; padding: 2px 0; font-size: 14px; }
  `]
})
export class VinoListComponent implements OnInit {
  items = signal<Vino[]>([]);
  page = signal<Page<Vino> | null>(null);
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
  form: VinoForm = { ...FORM_VACIO };
  private readonly catalogo = inject(CatalogoOpcionesService);
  readonly tiposUva = this.catalogo.opciones('tipos-uva');
  readonly tiposVino = this.catalogo.opciones('tipos-vino');
  lotes = signal<Lote[]>([]);
  /** De qué vinos se compone el vino abierto, si es de coupage. */
  composicion = signal<{ vinoId: number; nombre: string; litros: number; porcentaje: number }[]>([]);

  private readonly confirmacion = inject(ConfirmacionService);
  constructor(private api: ApiService) {
    editarDesdeUrl<Vino>('vinos', v => this.openForm(v));
  }

  ngOnInit() {
    this.load(0);
    // Los tipos llegan del servicio de catálogo; los lotes son pocos.
    this.api.getPage<Lote>('lotes', 0, 500).subscribe(p => this.lotes.set(p.content));
  }

  nombreDe(opciones: Opcion[], id: number | null): string {
    return opciones.find(o => o.id === id)?.nombre ?? '-';
  }

  codigoLote(id: number | null): string {
    return this.lotes().find(l => l.id === id)?.codigo ?? '-';
  }

  load(page: number) {
    this.api.getPage<Vino>('vinos', page).subscribe(p => { this.page.set(p); this.items.set(p.content); this.currentPage.set(p.number); });
  }

  openForm(v?: Vino) {
    if (v) { const { id, ...datos } = v; this.editing.set(true); this.editId = id; this.form = { ...datos }; }
    else { this.editing.set(false); this.form = { ...FORM_VACIO }; }
    this.errorForm.set(null);
    this.composicion.set([]);
    if (v) this.cargarComposicion(v.id);
    this.showForm.set(true);
  }

  private cargarComposicion(id: number) {
    this.api.get<{ vinoId: number; litros: number }[]>(`vinos/${id}/composicion`).subscribe(partes => {
      if (!partes.length) return;
      const total = partes.reduce((t, p) => t + Number(p.litros), 0);
      // Los vinos de origen pueden no estar en la página que se ve: se piden todos (son pocos).
      this.api.getPage<Vino>('vinos', 0, 500).subscribe(p => this.composicion.set(partes.map(c => ({
        vinoId: c.vinoId,
        nombre: p.content.find(x => x.id === c.vinoId)?.nombre ?? `#${c.vinoId}`,
        litros: Number(c.litros),
        porcentaje: Math.round(Number(c.litros) * 1000 / total) / 10,
      }))));
    });
  }

  closeForm() { this.showForm.set(false); }

  guardar() {
    if (this.guardando()) return;
    this.guardando.set(true);
    const obs = this.editing() ? this.api.put<Vino>(`vinos/${this.editId}`, this.form) : this.api.post<Vino>('vinos', this.form);
    obs.pipe(finalize(() => this.guardando.set(false))).subscribe({ next: () => { this.closeForm(); this.load(this.currentPage()); }, error: err => this.errorForm.set(mensajeError(err, 'No se pudo guardar')) });
  }

  async eliminar(id: number) {
    const nombre = this.items().find(x => x.id === id)?.nombre;
    const mensaje = `¿Eliminar el vino${nombre ? ` «${nombre}»` : ''}? No se puede deshacer.`;
    if (!(await this.confirmacion.pedir(mensaje, { aceptar: 'Eliminar', peligro: true }))) return;
    this.api.delete(`vinos/${id}`).subscribe({
      next: () => { this.errorListado.set(null); this.load(this.currentPage()); },
      error: err => this.errorListado.set(mensajeError(err, 'No se pudo eliminar')),
    });
  }
}
