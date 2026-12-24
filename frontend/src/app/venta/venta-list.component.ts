import { Component, OnInit, computed, signal, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { SiAdminDirective } from '../auth/si-admin.directive';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../auth/auth.service';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { FichaModalComponent } from '../shared/ficha-modal.component';
import { ConfirmacionService } from '../shared/confirmacion.service';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

interface Venta {
  id: number; fecha: string; botellaId: number; cantidad: number;
  precioUnitario: number; precioTotal: number; observaciones: string | null;
}
interface Botella { id: number; cantidad: number; vinoId: number | null; codigoBarras: string | null; }
interface Vino { id: number; nombre: string; }
interface LineaResumen { periodo: string; vinoId: number | null; vino: string; unidades: number; importe: number; }
interface Resumen { unidades: number; importe: number; lineas: LineaResumen[]; }
interface VentaForm { botellaId: number | null; cantidad: number; precioUnitario: number | null; observaciones: string | null; }

const FORM_VACIO: VentaForm = { botellaId: null, cantidad: 1, precioUnitario: null, observaciones: null };

@Component({
  selector: 'app-venta-list',
  standalone: true,
  imports: [CampoValidadoDirective, FichaModalComponent, FormsModule, CommonModule, SiAdminDirective],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px">
        <h2>Ventas</h2>
        <div style="display:flex; gap:8px">
          <button class="btn btn-secondary" (click)="exportar()" [disabled]="exportando()" title="CSV para Excel con las fechas elegidas">{{ exportando() ? 'Generando…' : 'Exportar CSV' }}</button>
          <button *siAdmin class="btn btn-primary" (click)="openForm()">+ Nueva Venta</button>
        </div>
      </div>

      <div class="form-row" style="align-items:end">
        <div class="form-group"><label for="venta-desde">Desde</label><input id="venta-desde" type="date" [(ngModel)]="desde" (ngModelChange)="filtrar()"></div>
        <div class="form-group"><label for="venta-hasta">Hasta</label><input id="venta-hasta" type="date" [(ngModel)]="hasta" (ngModelChange)="filtrar()"></div>
        <div class="form-group"><label for="venta-botellaFiltro">Botella</label>
          <select id="venta-botellaFiltro" [(ngModel)]="botellaFiltro" (ngModelChange)="filtrar()">
            <option [ngValue]="null">Todas</option>
            @for (b of botellas(); track b.id) { <option [ngValue]="b.id">{{ etiquetaBotella(b) }}</option> }
          </select>
        </div>
        <div class="form-group">
          <button class="btn btn-secondary" (click)="limpiarFiltros()" [disabled]="!hayFiltros()">Quitar filtros</button>
        </div>
      </div>

      @if (resumen(); as r) {
        <div class="alert alert-info" role="status" style="display:flex; gap:24px; flex-wrap:wrap; align-items:center">
          <span><strong>{{ r.unidades }}</strong> botellas vendidas</span>
          <span><strong>{{ r.importe | number:'1.2-2' }} €</strong> de importe</span>
          @if (r.lineas.length) {
            <button class="btn btn-secondary btn-sm" (click)="verDesglose.set(!verDesglose())">
              {{ verDesglose() ? 'Ocultar' : 'Ver' }} desglose por mes y vino
            </button>
          }
        </div>
        @if (verDesglose() && r.lineas.length) {
          <div class="table-responsive" style="margin-bottom:16px"><table>
            <thead><tr><th>Mes</th><th>Vino</th><th>Unidades</th><th>Importe</th></tr></thead>
            <tbody>
              @for (l of r.lineas; track l.periodo + '-' + l.vinoId) {
                <tr><td>{{ l.periodo }}</td><td>{{ l.vino }}</td><td>{{ l.unidades }}</td><td>{{ l.importe | number:'1.2-2' }} €</td></tr>
              }
            </tbody>
          </table></div>
        }
      }

      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }

      <div class="table-responsive"><table>
        <thead><tr><th>Fecha</th><th>Botella</th><th>Cantidad</th><th>Precio ud.</th><th>Total</th><th>Observaciones</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (v of items(); track v.id) {
            <tr>
              <td>{{ v.fecha | date:'dd/MM/yyyy HH:mm' }}</td>
              <td>{{ etiquetaBotellaId(v.botellaId) }}</td>
              <td>{{ v.cantidad }}</td>
              <td>{{ v.precioUnitario | number:'1.2-2' }} €</td>
              <td>{{ v.precioTotal | number:'1.2-2' }} €</td>
              <td>{{ v.observaciones ?? '-' }}</td>
              <td><button *siAdmin class="btn btn-danger btn-sm" (click)="eliminar(v)">Eliminar</button></td>
            </tr>
          } @empty {
            <tr><td colspan="7" style="text-align:center; color:#888">No hay ventas{{ hayFiltros() ? ' con estos filtros' : '' }}.</td></tr>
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
        <h3>Nueva Venta</h3>
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-group"><label for="venta-botellaId">Botella *</label>
            <select id="venta-botellaId" [(ngModel)]="form.botellaId" name="botellaId" required>
              <option [ngValue]="null">-- Seleccione una botella --</option>
              @for (b of botellasConStock(); track b.id) { <option [ngValue]="b.id">{{ etiquetaBotella(b) }} · {{ b.cantidad }} en stock</option> }
            </select>
            @if (!botellasConStock().length) { <small style="color:#888">No hay botellas con stock.</small> }
          </div>
          <div class="form-row">
            <div class="form-group"><label for="venta-cantidad">Cantidad *</label>
              <input id="venta-cantidad" type="number" min="1" [max]="stockElegido() ?? null" [(ngModel)]="form.cantidad" name="cantidad" required>
              @if (stockElegido() !== null) { <small style="color:#888">Disponibles: {{ stockElegido() }}</small> }
            </div>
            <div class="form-group"><label for="venta-precioUnitario">Precio unitario (€) *</label>
              <input id="venta-precioUnitario" type="number" min="0" step="0.01" [(ngModel)]="form.precioUnitario" name="precioUnitario" required>
            </div>
          </div>
          @if (form.precioUnitario !== null && form.cantidad > 0) {
            <div style="margin-bottom:12px">Total: <strong>{{ form.precioUnitario * form.cantidad | number:'1.2-2' }} €</strong></div>
          }
          <div class="form-group"><label for="venta-observaciones">Observaciones</label><textarea id="venta-observaciones" [(ngModel)]="form.observaciones" name="observaciones" rows="2"></textarea></div>
          <!-- 409 si no hay stock suficiente, 400 con los campos si la validación falla. -->
          @if (errorForm()) { <div class="alert alert-error" role="alert">{{ errorForm() }}</div> }
          <div style="display:flex; gap:8px; margin-top:16px">
            <button type="submit" class="btn btn-primary" [disabled]="guardando() || !form.botellaId || form.precioUnitario === null || form.cantidad < 1">Vender</button>
            <button type="button" class="btn btn-secondary" (click)="closeForm()">Cancelar</button>
          </div>
        </form>
      </app-ficha-modal>
    }
  `
})
export class VentaListComponent implements OnInit {
  items = signal<Venta[]>([]);
  page = signal<Page<Venta> | null>(null);
  currentPage = signal(0);
  resumen = signal<Resumen | null>(null);
  verDesglose = signal(false);
  errorListado = signal<string | null>(null);
  exportando = signal(false);

  botellas = signal<Botella[]>([]);
  vinos = signal<Vino[]>([]);
  botellasConStock = computed(() => this.botellas().filter(b => b.cantidad > 0));

  desde: string | null = null;

  /** CSV de las ventas entre las fechas elegidas. */
  exportar() {
    this.exportando.set(true);
    this.errorListado.set(null);
    this.api.descargar('exportar/ventas', { desde: this.desde, hasta: this.hasta }, 'ventas.csv').subscribe({
      next: () => this.exportando.set(false),
      error: err => { this.exportando.set(false); this.errorListado.set(mensajeError(err, 'No se pudo exportar')); }
    });
  }

  hasta: string | null = null;
  botellaFiltro: number | null = null;

  showForm = signal(false);
  guardando = signal(false);
  errorForm = signal<string | null>(null);
  form: VentaForm = { ...FORM_VACIO };

  private readonly auth = inject(AuthService);
  private readonly confirmacion = inject(ConfirmacionService);
  constructor(private api: ApiService, private route: ActivatedRoute, private router: Router) {}

  ngOnInit() {
    // Accesos rápidos: /ventas?botellaId=3 filtra por botella; con &nueva=1 abre además el alta con ella elegida.
    const params = this.route.snapshot.queryParamMap;
    const botellaId = Number(params.get('botellaId')) || null;
    this.botellaFiltro = botellaId;
    this.cargarBotellas();
    this.api.getPage<Vino>('vinos', 0, 1000).subscribe(p => this.vinos.set(p.content));
    this.filtrar();
    if (params.get('nueva') && this.auth.esAdmin()) {
      this.openForm(botellaId);
      this.router.navigate([], { queryParams: { nueva: null }, queryParamsHandling: 'merge', replaceUrl: true });
    }
  }

  stockElegido(): number | null {
    return this.botellas().find(b => b.id === this.form.botellaId)?.cantidad ?? null;
  }

  hayFiltros(): boolean {
    return !!(this.desde || this.hasta || this.botellaFiltro);
  }

  etiquetaBotella(b: Botella): string {
    const vino = this.vinos().find(v => v.id === b.vinoId)?.nombre ?? 'Sin vino';
    return `#${b.id} ${vino}${b.codigoBarras ? ' (' + b.codigoBarras + ')' : ''}`;
  }

  etiquetaBotellaId(id: number): string {
    const b = this.botellas().find(x => x.id === id);
    return b ? this.etiquetaBotella(b) : `#${id}`;
  }

  filtrar() {
    this.load(0);
    // El resumen no filtra por botella: da el contexto del periodo.
    this.api.get<Resumen>('ventas/resumen', { desde: this.desde, hasta: this.hasta })
      .subscribe({ next: r => this.resumen.set(r), error: () => this.resumen.set(null) });
  }

  limpiarFiltros() {
    this.desde = null; this.hasta = null; this.botellaFiltro = null;
    this.router.navigate([], { queryParams: {}, replaceUrl: true });
    this.filtrar();
  }

  load(page: number) {
    this.errorListado.set(null);
    this.api.getPage<Venta>('ventas', page, 20, { desde: this.desde, hasta: this.hasta, botellaId: this.botellaFiltro })
      .subscribe({
        next: p => { this.page.set(p); this.items.set(p.content); this.currentPage.set(p.number); },
        error: err => this.errorListado.set(mensajeError(err, 'No se pudieron cargar las ventas'))
      });
  }

  openForm(botellaId: number | null = null) {
    this.form = { ...FORM_VACIO, botellaId };
    this.errorForm.set(null);
    this.showForm.set(true);
  }

  closeForm() { this.showForm.set(false); }

  guardar() {
    this.guardando.set(true);
    this.errorForm.set(null);
    this.api.post<Venta>('ventas', this.form).subscribe({
      next: () => {
        this.guardando.set(false);
        this.closeForm();
        this.cargarBotellas();  // el stock ha cambiado
        this.filtrar();
      },
      error: err => {
        this.guardando.set(false);
        this.errorForm.set(mensajeError(err, 'No se pudo registrar la venta'));
      }
    });
  }

  async eliminar(v: Venta) {
    const mensaje = `¿Eliminar la venta de ${v.cantidad} botella(s)? Se devolverán al stock de ${this.etiquetaBotellaId(v.botellaId)}.`;
    if (!(await this.confirmacion.pedir(mensaje, { aceptar: 'Eliminar', peligro: true }))) return;
    this.api.delete(`ventas/${v.id}`).subscribe({
      next: () => { this.cargarBotellas(); this.filtrar(); },
      error: err => this.errorListado.set(mensajeError(err, 'No se pudo eliminar la venta'))
    });
  }

  private cargarBotellas() {
    this.api.getPage<Botella>('botellas', 0, 1000).subscribe(p => this.botellas.set(p.content));
  }
}
