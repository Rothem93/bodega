import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../auth/auth.service';
import { SiAdminDirective } from '../auth/si-admin.directive';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { InfoStock, MOTIVOS, TIPOS_STOCK, TipoStock, esMaterial, infoStock, unidadElemento } from '../shared/stock';
import { FichaModalComponent } from '../shared/ficha-modal.component';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

interface Movimiento {
  id: number; tipo: TipoStock; entidadId: number; nombreEntidad: string | null; motivo: string;
  cantidad: number; cantidadResultante: number; fecha: string; usuario: string | null;
  referencia: string | null; observaciones: string | null;
}
/** Lo común de corchos, botellas, barricas…: lo que hace falta para elegirlos y ver su stock. */
interface ElementoStock { id: number; nombre?: string; codigoBarras: string | null; cantidad: number; unidad?: string | null; }
type Modo = 'entrada' | 'ajuste';
interface MovimientoForm { tipo: TipoStock | null; entidadId: number | null; cantidad: number | null; referencia: string | null; observaciones: string | null; }

const FORM_VACIO: MovimientoForm = { tipo: null, entidadId: null, cantidad: null, referencia: null, observaciones: null };

@Component({
  selector: 'app-movimiento-list',
  standalone: true,
  imports: [CampoValidadoDirective, FichaModalComponent, FormsModule, CommonModule, RouterLink, SiAdminDirective],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px; gap:8px; flex-wrap:wrap">
        <h2>Movimientos de stock</h2>
        <div style="display:flex; gap:8px">
          <button class="btn btn-primary" data-guia="movimientos-entrada" (click)="openForm('entrada')">+ Entrada</button>
          <button *siAdmin class="btn btn-secondary" data-guia="movimientos-ajuste" (click)="openForm('ajuste')">Ajuste de inventario</button>
          <button class="btn btn-secondary" data-guia="movimientos-exportar" (click)="exportar()" [disabled]="exportando()" title="CSV para Excel con los filtros actuales">{{ exportando() ? 'Generando…' : 'Exportar CSV' }}</button>
        </div>
      </div>

      <div class="form-row" style="align-items:end" data-guia="movimientos-filtros">
        <div class="form-group"><label for="movimiento-tipoFiltro">Tipo</label>
          <select id="movimiento-tipoFiltro" [(ngModel)]="tipoFiltro" (ngModelChange)="cambiarTipoFiltro()">
            <option [ngValue]="null">Todos</option>
            @for (t of tipos; track t.tipo) { <option [ngValue]="t.tipo">{{ t.nombre }}</option> }
          </select>
        </div>
        <div class="form-group"><label for="movimiento-entidadFiltro">Elemento</label>
          <select id="movimiento-entidadFiltro" [(ngModel)]="entidadFiltro" (ngModelChange)="filtrar()" [disabled]="!tipoFiltro">
            <option [ngValue]="null">Todos</option>
            @for (e of elementosFiltro(); track e.id) { <option [ngValue]="e.id">{{ nombreElemento(e) }}</option> }
          </select>
        </div>
        <div class="form-group"><label for="movimiento-motivoFiltro">Motivo</label>
          <select id="movimiento-motivoFiltro" [(ngModel)]="motivoFiltro" (ngModelChange)="filtrar()">
            <option [ngValue]="null">Todos</option>
            @for (m of motivos; track m[0]) { <option [ngValue]="m[0]">{{ m[1] }}</option> }
          </select>
        </div>
        <div class="form-group"><label for="movimiento-desde">Desde</label><input id="movimiento-desde" type="date" [(ngModel)]="desde" (ngModelChange)="filtrar()"></div>
        <div class="form-group"><label for="movimiento-hasta">Hasta</label><input id="movimiento-hasta" type="date" [(ngModel)]="hasta" (ngModelChange)="filtrar()"></div>
        <div class="form-group">
          <button class="btn btn-secondary" (click)="limpiarFiltros()" [disabled]="!hayFiltros()">Quitar filtros</button>
        </div>
      </div>

      @if (aviso()) { <div class="alert alert-success" role="status">{{ aviso() }}</div> }
      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }

      <div class="table-responsive"><table>
        <thead><tr><th>Fecha</th><th>Elemento</th><th>Motivo</th><th>Cambio</th><th>Queda</th><th>Usuario</th><th>Detalle</th></tr></thead>
        <tbody>
          @for (m of items(); track m.id) {
            <tr>
              <td>{{ m.fecha | date:'dd/MM/yyyy HH:mm' }}</td>
              <td>
                <small style="color:#888">{{ info(m.tipo)?.nombre }}</small><br>
                @if (m.nombreEntidad) {
                  <a [routerLink]="['/' + (info(m.tipo)?.api ?? '')]" [queryParams]="{ editar: m.entidadId }">{{ m.nombreEntidad }}</a>
                } @else { #{{ m.entidadId }} <small style="color:#888">(borrado)</small> }
              </td>
              <td>{{ motivo(m.motivo) }}</td>
              <td [style.color]="m.cantidad < 0 ? '#c62828' : '#2e7d32'" style="font-weight:600; white-space:nowrap">
                {{ m.cantidad > 0 ? '+' : '' }}{{ m.cantidad | number:'1.0-3' }} {{ info(m.tipo)?.unidad }}
              </td>
              <td style="white-space:nowrap">{{ m.cantidadResultante | number:'1.0-3' }}</td>
              <td>{{ m.usuario ?? '-' }}</td>
              <td>{{ m.referencia ?? '' }}{{ m.referencia && m.observaciones ? ' · ' : '' }}{{ m.observaciones ?? '' }}</td>
            </tr>
          } @empty {
            <tr><td colspan="7" style="text-align:center; color:#888">No hay movimientos{{ hayFiltros() ? ' con estos filtros' : '' }}.</td></tr>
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

    @if (modo(); as modoActual) {
      <app-ficha-modal (cerrar)="closeForm()">
        <h3>{{ modoActual === 'entrada' ? 'Entrada de mercancía' : 'Ajuste de inventario' }}</h3>
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-row">
            <div class="form-group"><label for="movimiento-tipo">Tipo *</label>
              <select id="movimiento-tipo" [(ngModel)]="form.tipo" name="tipo" (ngModelChange)="cambiarTipoForm()" required>
                <option [ngValue]="null">-- Seleccione --</option>
                @for (t of tiposForm(); track t.tipo) { <option [ngValue]="t.tipo">{{ t.nombre }}</option> }
              </select>
            </div>
            <div class="form-group"><label for="movimiento-entidadId">Elemento *</label>
              <select id="movimiento-entidadId" [(ngModel)]="form.entidadId" name="entidadId" [disabled]="!form.tipo" required>
                <option [ngValue]="null">-- Seleccione --</option>
                @for (e of elementosForm(); track e.id) { <option [ngValue]="e.id">{{ nombreElemento(e) }} · {{ e.cantidad }} {{ unidad(e) }}</option> }
              </select>
            </div>
          </div>
          <div class="form-group">
            <label for="movimiento-cantidad">{{ modoActual === 'entrada' ? 'Cantidad que entra *' : 'Cantidad contada *' }}</label>
            <input id="movimiento-cantidad" type="number" [min]="modoActual === 'entrada' ? 1 : 0" [step]="info(form.tipo)?.enteros === false ? 0.001 : 1"
                   [(ngModel)]="form.cantidad" name="cantidad" required>
            @if (stockActual() !== null) {
              <small style="color:#888">
                Ahora: {{ stockActual() }} {{ unidad(elementoForm()) }}
                @if (form.cantidad !== null) {
                  · quedará {{ resultado() | number:'1.0-3' }}
                  @if (modoActual === 'ajuste') { ({{ diferencia() > 0 ? '+' : '' }}{{ diferencia() | number:'1.0-3' }}) }
                }
              </small>
            }
          </div>
          @if (modoActual === 'entrada') {
            <div class="form-group"><label for="movimiento-referencia">Referencia</label>
              <input id="movimiento-referencia" [(ngModel)]="form.referencia" name="referencia" maxlength="255" placeholder="Albarán, proveedor…">
            </div>
          }
          <div class="form-group">
            <label for="movimiento-observaciones">{{ modoActual === 'ajuste' ? 'Motivo del ajuste *' : 'Observaciones' }}</label>
            <textarea id="movimiento-observaciones" [(ngModel)]="form.observaciones" name="observaciones" rows="2" maxlength="500"
                      [placeholder]="modoActual === 'ajuste' ? 'Recuento, rotura, merma…' : ''"></textarea>
          </div>
          @if (errorForm()) { <div class="alert alert-error" role="alert">{{ errorForm() }}</div> }
          <div style="display:flex; gap:8px; margin-top:16px">
            <button type="submit" class="btn btn-primary" [disabled]="guardando() || !formValido()">Guardar</button>
            <button type="button" class="btn btn-secondary" (click)="closeForm()">Cancelar</button>
          </div>
        </form>
      </app-ficha-modal>
    }
  `
})
export class MovimientoListComponent implements OnInit {
  readonly tipos = TIPOS_STOCK;
  readonly motivos = Object.entries(MOTIVOS);

  items = signal<Movimiento[]>([]);
  page = signal<Page<Movimiento> | null>(null);
  currentPage = signal(0);
  errorListado = signal<string | null>(null);
  exportando = signal(false);
  aviso = signal<string | null>(null);

  tipoFiltro: TipoStock | null = null;
  entidadFiltro: number | null = null;
  motivoFiltro: string | null = null;
  desde: string | null = null;

  /** CSV con los mismos filtros que el listado. */
  exportar() {
    this.exportando.set(true);
    this.errorListado.set(null);
    this.api.descargar('exportar/movimientos', {
      tipo: this.tipoFiltro, entidadId: this.entidadFiltro, motivo: this.motivoFiltro, desde: this.desde, hasta: this.hasta
    }, 'movimientos.csv').subscribe({
      next: () => this.exportando.set(false),
      error: err => { this.exportando.set(false); this.errorListado.set(mensajeError(err, 'No se pudo exportar')); }
    });
  }

  hasta: string | null = null;
  elementosFiltro = signal<ElementoStock[]>([]);

  modo = signal<Modo | null>(null);
  form: MovimientoForm = { ...FORM_VACIO };
  elementosForm = signal<ElementoStock[]>([]);
  errorForm = signal<string | null>(null);
  guardando = signal(false);
  private readonly auth = inject(AuthService);
  /** El operario solo da entrada a materiales; las botellas y los ajustes son del administrador. */
  tiposForm = computed(() => this.modo() !== 'entrada' ? TIPOS_STOCK
    : TIPOS_STOCK.filter(t => t.admiteEntrada && (this.auth.esAdmin() || esMaterial(t.tipo))));

  constructor(private api: ApiService, private route: ActivatedRoute, private router: Router) {}

  ngOnInit() {
    // Desde la ficha de un elemento: /movimientos?tipo=CORCHO&entidadId=3, con &accion=entrada|ajuste para abrir el alta.
    const params = this.route.snapshot.queryParamMap;
    const tipo = infoStock(params.get('tipo'))?.tipo ?? null;
    const entidadId = Number(params.get('entidadId')) || null;
    this.tipoFiltro = tipo;
    this.entidadFiltro = tipo ? entidadId : null;
    if (tipo) this.cargarElementos(tipo, this.elementosFiltro);
    this.filtrar();
    const accion = params.get('accion');
    if (accion === 'entrada' || accion === 'ajuste') {
      this.openForm(accion, tipo, entidadId);
      this.router.navigate([], { queryParams: { accion: null }, queryParamsHandling: 'merge', replaceUrl: true });
    }
  }

  info(tipo: string | null | undefined): InfoStock | undefined { return infoStock(tipo); }

  motivo(codigo: string): string { return MOTIVOS[codigo] ?? codigo; }

  unidad(e: ElementoStock | null | undefined): string { return unidadElemento(this.form.tipo, e); }
  elementoForm(): ElementoStock | undefined { return this.elementosForm().find(e => e.id === this.form.entidadId); }
  nombreElemento(e: ElementoStock): string { return e.nombre ?? e.codigoBarras ?? `#${e.id}`; }

  hayFiltros(): boolean {
    return !!(this.tipoFiltro || this.motivoFiltro || this.desde || this.hasta);
  }

  cambiarTipoFiltro() {
    this.entidadFiltro = null;
    this.elementosFiltro.set([]);
    if (this.tipoFiltro) this.cargarElementos(this.tipoFiltro, this.elementosFiltro);
    this.filtrar();
  }

  filtrar() { this.load(0); }

  limpiarFiltros() {
    this.tipoFiltro = null; this.entidadFiltro = null; this.motivoFiltro = null; this.desde = null; this.hasta = null;
    this.elementosFiltro.set([]);
    this.router.navigate([], { queryParams: {}, replaceUrl: true });
    this.filtrar();
  }

  load(page: number) {
    this.errorListado.set(null);
    this.api.getPage<Movimiento>('movimientos', page, 20, {
      tipo: this.tipoFiltro, entidadId: this.entidadFiltro, motivo: this.motivoFiltro, desde: this.desde, hasta: this.hasta
    }).subscribe({
      next: p => { this.page.set(p); this.items.set(p.content); this.currentPage.set(p.number); },
      error: err => this.errorListado.set(mensajeError(err, 'No se pudieron cargar los movimientos'))
    });
  }

  openForm(modo: Modo, tipo: TipoStock | null = this.tipoFiltro, entidadId: number | null = this.entidadFiltro) {
    if (modo === 'ajuste' && !this.auth.esAdmin()) return;
    this.modo.set(modo);
    const permitido = this.tiposForm().some(t => t.tipo === tipo) ? tipo : null;
    this.form = { ...FORM_VACIO, tipo: permitido, entidadId: permitido ? entidadId : null };
    this.elementosForm.set([]);
    if (permitido) this.cargarElementos(permitido, this.elementosForm);
    this.errorForm.set(null);
    this.aviso.set(null);
  }

  closeForm() { this.modo.set(null); }

  cambiarTipoForm() {
    this.form.entidadId = null;
    this.elementosForm.set([]);
    if (this.form.tipo) this.cargarElementos(this.form.tipo, this.elementosForm);
  }

  stockActual(): number | null {
    return this.elementosForm().find(e => e.id === this.form.entidadId)?.cantidad ?? null;
  }

  resultado(): number {
    const cantidad = this.form.cantidad ?? 0;
    return this.modo() === 'entrada' ? (this.stockActual() ?? 0) + cantidad : cantidad;
  }

  diferencia(): number { return this.resultado() - (this.stockActual() ?? 0); }

  formValido(): boolean {
    const f = this.form;
    if (!f.tipo || !f.entidadId || f.cantidad === null || f.cantidad === undefined) return false;
    if (this.modo() === 'entrada' ? f.cantidad <= 0 : f.cantidad < 0) return false;
    return this.modo() === 'entrada' || !!f.observaciones?.trim();
  }

  guardar() {
    const modo = this.modo();
    if (!modo || !this.formValido()) return;
    const f = this.form;
    const cuerpo = modo === 'entrada'
      ? { tipo: f.tipo, entidadId: f.entidadId, cantidad: f.cantidad, referencia: f.referencia, observaciones: f.observaciones }
      : { tipo: f.tipo, entidadId: f.entidadId, cantidadContada: f.cantidad, observaciones: f.observaciones };
    this.guardando.set(true);
    this.errorForm.set(null);
    this.api.post<Movimiento | null>(`movimientos/${modo}`, cuerpo).subscribe({
      next: m => {
        this.guardando.set(false);
        this.closeForm();
        this.aviso.set(m ? `Movimiento guardado (${this.motivo(m.motivo).toLowerCase()}): quedan ${m.cantidadResultante} ${this.info(m.tipo)?.unidad ?? ''} de ${m.nombreEntidad ?? '#' + m.entidadId}.`
                         : 'El stock ya era el contado: no hay cambios.');
        if (this.tipoFiltro) this.cargarElementos(this.tipoFiltro, this.elementosFiltro);
        this.filtrar();
      },
      error: err => {
        this.guardando.set(false);
        this.errorForm.set(mensajeError(err, 'No se pudo guardar el movimiento'));
      }
    });
  }

  private cargarElementos(tipo: TipoStock, destino: { set(v: ElementoStock[]): void }) {
    const ruta = infoStock(tipo)?.api;
    if (!ruta) return;
    this.api.getPage<ElementoStock>(ruta, 0, 500).subscribe(p => destino.set(p.content));
  }
}
