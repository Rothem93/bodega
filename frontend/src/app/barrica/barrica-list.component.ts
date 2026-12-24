import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { CommonModule } from '@angular/common';
import { SiAdminDirective } from '../auth/si-admin.directive';
import { RouterLink } from '@angular/router';
import { unidadProducto } from '../shared/stock';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { editarDesdeUrl } from '../shared/editar-desde-url';
import { CatalogoOpcionesService } from '../shared/catalogo-opciones.service';
import { FichaModalComponent } from '../shared/ficha-modal.component';
import { ConfirmacionService } from '../shared/confirmacion.service';
import { CampoCodigoComponent } from '../shared/campo-codigo.component';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

type TipoRecipiente = 'BARRICA' | 'DEPOSITO' | 'TINA';

export const TIPOS_RECIPIENTE: Record<TipoRecipiente, string> = { BARRICA: 'Barrica', DEPOSITO: 'Depósito', TINA: 'Tina' };

interface Barrica {
  id: number; nombre: string; tipoRecipiente: TipoRecipiente; capacidad: number; cantidad: number;
  fechaLlenado: string | null; fechaVaciado: string | null;
  graduacion: number | null; umbralWarning: number | null;
  tipoBarricaId: number | null; vinoId: number | null; codigoBarras: string | null; version: number | null;
  tostado: Tostado | null; anioBarrica: number | null; usos: number | null;
  zona: string | null; fila: string | null; altura: string | null;
}
type Tostado = 'LIGERO' | 'MEDIO' | 'MEDIO_PLUS' | 'FUERTE';
const TOSTADOS: { valor: Tostado; nombre: string }[] = [
  { valor: 'LIGERO', nombre: 'Ligero' }, { valor: 'MEDIO', nombre: 'Medio' },
  { valor: 'MEDIO_PLUS', nombre: 'Medio plus' }, { valor: 'FUERTE', nombre: 'Fuerte' },
];
interface Vino { id: number; nombre: string; }
type BarricaForm = Omit<Barrica, 'id' | 'version'>;

const FORM_VACIO: BarricaForm = {
  nombre: '', tipoRecipiente: 'BARRICA', capacidad: 0, cantidad: 0, fechaLlenado: null, fechaVaciado: null,
  graduacion: null, umbralWarning: null, tipoBarricaId: null, vinoId: null, codigoBarras: null,
  tostado: null, anioBarrica: null, usos: 0, zona: null, fila: null, altura: null
};

interface OperacionFicha {
  id: number; tipo: string; fecha: string; barricaOrigenId: number | null; litros: number; mermaLitros: number;
  origenes: { barricaId: number }[]; productoEnologicoId: number | null; cantidadProducto: number | null; dosis: number | null;
}

@Component({
  selector: 'app-barrica-list',
  standalone: true,
  imports: [CampoCodigoComponent, CampoValidadoDirective, FichaModalComponent, FormsModule, CommonModule, RouterLink, SiAdminDirective],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px">
        <h2>Recipientes</h2>
        <div class="cabecera-acciones">
          <a *siAdmin class="btn btn-secondary" routerLink="/codigos" [queryParams]="{ tipo: 'barrica' }">Imprimir códigos</a>
          <button *siAdmin class="btn btn-primary" (click)="openForm()">+ Nuevo recipiente</button>
        </div>
      </div>

      <div class="chips" role="group" aria-label="Filtrar por tipo de recipiente">
        <button type="button" class="chip" [class.active]="filtroTipo() === null" [attr.aria-pressed]="filtroTipo() === null" (click)="filtrar(null)">Todos</button>
        @for (t of tiposRecipiente; track t) {
          <button type="button" class="chip" [class.active]="filtroTipo() === t" [attr.aria-pressed]="filtroTipo() === t" (click)="filtrar(t)">{{ nombreRecipiente(t) }}</button>
        }
      </div>

      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }
      <div class="table-responsive"><table>
        <thead>
          <tr>
            <th>Nombre</th><th>Recipiente</th><th>Tipo de barrica</th><th>Vino</th><th>Capacidad</th><th>Cantidad</th><th>Graduación</th><th>Ubicación</th>
            <th>Cód. Barras</th><th>Acciones</th>
          </tr>
        </thead>
        <tbody>
          @for (b of items(); track b.id) {
            <tr>
              <td>{{ b.nombre }}</td>
              <td>{{ nombreRecipiente(b.tipoRecipiente) }}</td>
              <td>{{ b.tipoRecipiente === 'BARRICA' ? catalogo.nombre('tipos-barrica', b.tipoBarricaId) : '' }}</td>
              <td>{{ nombreVino(b.vinoId) }}</td>
              <td>{{ b.capacidad }}L</td>
              <td [style.color]="b.umbralWarning && b.cantidad <= b.umbralWarning ? '#c62828' : ''">
                {{ b.cantidad }}L
              </td>
              <td>{{ b.graduacion ?? '-' }}</td>
              <td>{{ ubicacion(b) }}</td>
              <td><code>{{ b.codigoBarras ?? '-' }}</code></td>
              <td>
                <a class="btn btn-secondary btn-sm" [routerLink]="['/movimientos']" [queryParams]="{ tipo: 'BARRICA', entidadId: b.id }" style="margin-right:4px; text-decoration:none">Historial</a>
                <button *siAdmin class="btn btn-secondary btn-sm" (click)="openForm(b)">Editar</button>
                <button *siAdmin class="btn btn-danger btn-sm" (click)="eliminar(b.id)" style="margin-left:4px">Eliminar</button>
              </td>
            </tr>
          } @empty {
            <tr><td colspan="9" style="text-align:center; color:#888">No hay recipientes{{ filtroTipo() ? ' de este tipo' : '' }}.</td></tr>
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
        <h3>{{ editing() ? 'Editar' : 'Nuevo' }} recipiente</h3>
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-row">
            <div class="form-group">
              <label for="barrica-nombre">Nombre *</label>
              <input id="barrica-nombre" [(ngModel)]="form.nombre" name="nombre" required>
            </div>
            <div class="form-group">
              <label for="barrica-tipoRecipiente">Recipiente *</label>
              <select id="barrica-tipoRecipiente" [(ngModel)]="form.tipoRecipiente" (ngModelChange)="cambiarRecipiente($event)" name="tipoRecipiente" required>
                @for (t of tiposRecipiente; track t) { <option [ngValue]="t">{{ nombreRecipiente(t) }}</option> }
              </select>
            </div>
          </div>
          <div class="form-row">
            <app-campo-codigo prefijo="barrica" tipo="barrica" [idActual]="editing() ? editId : null" [(codigo)]="form.codigoBarras" />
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
          @if (form.tipoRecipiente === 'BARRICA') {
            <div class="form-group"><label for="barrica-tipoBarricaId">Tipo de barrica</label>
              <select id="barrica-tipoBarricaId" [(ngModel)]="form.tipoBarricaId" name="tipoBarricaId">
                <option [ngValue]="null">-</option>
                @for (t of tipos(); track t.id) { <option [ngValue]="t.id">{{ t.nombre }}</option> }
              </select>
            </div>
          }
          @if (form.tipoRecipiente === 'BARRICA') {
            <div class="form-row" style="grid-template-columns: repeat(3, 1fr)">
              <div class="form-group"><label for="barrica-tostado">Tostado</label>
                <select id="barrica-tostado" [(ngModel)]="form.tostado" name="tostado">
                  <option [ngValue]="null">-</option>
                  @for (t of tostados; track t.valor) { <option [ngValue]="t.valor">{{ t.nombre }}</option> }
                </select>
              </div>
              <div class="form-group"><label for="barrica-anioBarrica">Año de la barrica</label>
                <input id="barrica-anioBarrica" type="number" min="1900" max="2100" step="1" [(ngModel)]="form.anioBarrica" name="anioBarrica">
              </div>
              <div class="form-group"><label for="barrica-usos">Usos</label>
                <input id="barrica-usos" type="number" min="0" step="1" [(ngModel)]="form.usos" name="usos" aria-describedby="barrica-usos-ayuda">
                <small id="barrica-usos-ayuda" style="color:#666">Suma uno cada vez que se llena estando vacía.</small>
              </div>
            </div>
          }
          <fieldset style="border:1px solid #ddd; border-radius:6px; padding:6px 12px; margin:8px 0">
            <legend>Ubicación en la nave</legend>
            <div class="form-row" style="grid-template-columns: 2fr 1fr 1fr">
              <div class="form-group"><label for="barrica-zona">Zona</label><input id="barrica-zona" maxlength="50" [(ngModel)]="form.zona" name="zona" placeholder="Nave 1"></div>
              <div class="form-group"><label for="barrica-fila">Fila</label><input id="barrica-fila" maxlength="20" [(ngModel)]="form.fila" name="fila"></div>
              <div class="form-group"><label for="barrica-altura">Altura</label><input id="barrica-altura" maxlength="20" [(ngModel)]="form.altura" name="altura"></div>
            </div>
          </fieldset>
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
          @if (editing()) {
            <p style="margin:12px 0 0; font-size:13px"><a routerLink="/analisis" [queryParams]="{ barricaId: editId }" (click)="closeForm()">Ver análisis y evolución de este recipiente</a> · <a routerLink="/trazabilidad" [queryParams]="{ barricaId: editId }" (click)="closeForm()">Historial completo</a></p>
          }
          @if (operaciones().length) {
            <section aria-labelledby="barrica-operaciones-titulo" style="margin-top:12px">
              <h4 id="barrica-operaciones-titulo" style="margin:0 0 6px; font-size:14px">Últimas operaciones
                <a routerLink="/operaciones" (click)="closeForm()" style="font-weight:normal; font-size:13px">Ver todas</a></h4>
              <ul style="list-style:none; margin:0; padding:0; font-size:13px">
                @for (op of operaciones(); track op.id) {
                  <li style="padding:2px 0">{{ op.fecha | date:'short' }} · {{ op.texto }}</li>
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
  `
})
export class BarricaListComponent implements OnInit {
  readonly tostados = TOSTADOS;

  /** Zona · fila · altura, lo que haya. */
  ubicacion(b: Barrica): string {
    const partes = [b.zona, b.fila ? `fila ${b.fila}` : null, b.altura ? `altura ${b.altura}` : null].filter(Boolean);
    return partes.length ? partes.join(' · ') : '-';
  }

  /** Últimas operaciones del recipiente abierto (texto ya montado). */
  operaciones = signal<{ id: number; fecha: string; texto: string }[]>([]);
  readonly catalogo = inject(CatalogoOpcionesService);
  readonly tipos = this.catalogo.opciones('tipos-barrica');
  items = signal<Barrica[]>([]);
  page = signal<Page<Barrica> | null>(null);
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
  form: BarricaForm = { ...FORM_VACIO };
  vinos = signal<Vino[]>([]);
  readonly tiposRecipiente = Object.keys(TIPOS_RECIPIENTE) as TipoRecipiente[];
  /** Filtro del listado ({@code ?tipoRecipiente=}); nulo, todos. */
  readonly filtroTipo = signal<TipoRecipiente | null>(null);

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

  nombreRecipiente(t: TipoRecipiente): string { return TIPOS_RECIPIENTE[t] ?? t; }

  filtrar(tipo: TipoRecipiente | null) {
    this.filtroTipo.set(tipo);
    this.load(0);
  }

  /** El tipo de barrica (roble…) solo vale para barricas: el backend lo rechaza en depósitos y tinas. */
  cambiarRecipiente(tipo: TipoRecipiente) {
    if (tipo !== 'BARRICA') { this.form.tipoBarricaId = null; this.form.tostado = null; this.form.anioBarrica = null; }
  }

  load(page: number) {
    this.api.getPage<Barrica>('barricas', page, 20, { tipoRecipiente: this.filtroTipo() }).subscribe(p => {
      this.page.set(p);
      this.items.set(p.content);
      this.currentPage.set(p.number);
    });
  }

  openForm(b?: Barrica) {
    // Al editar se conservan las fechas de llenado y vaciado; antes se enviaban a null y se perdían.
    if (b) { const { id, version, ...datos } = b; this.editing.set(true); this.editId = id; this.editVersion = version ?? null; this.form = { ...datos }; }
    else { this.editing.set(false); this.form = { ...FORM_VACIO, tipoRecipiente: this.filtroTipo() ?? 'BARRICA' }; }
    this.errorForm.set(null);
    this.operaciones.set([]);
    if (b) this.cargarOperaciones(b.id);
    this.showForm.set(true);
  }

  /** Historial del recipiente (trasiegos, rellenos, mermas, coupages y tratamientos) para la ficha. */
  private cargarOperaciones(id: number) {
    this.api.getPage<OperacionFicha>('operaciones', 0, 10, { barricaId: id }).subscribe(p => {
      const ops = p.content;
      const pintar = (productos: { id: number; nombre: string; unidad: string }[]) => this.operaciones.set(ops.map(op => {
        const producto = productos.find(x => x.id === op.productoEnologicoId);
        const texto = op.tipo === 'TRATAMIENTO'
          ? `Tratamiento: ${producto?.nombre ?? '#' + op.productoEnologicoId} ${op.cantidadProducto} ${unidadProducto(producto?.unidad).simbolo} (${op.dosis}/hL)`
          : op.tipo === 'MERMA' ? `Merma: ${op.mermaLitros} L`
          : `${op.tipo.charAt(0) + op.tipo.slice(1).toLowerCase()}: ${op.barricaOrigenId === id || op.origenes.some(o => o.barricaId === id) ? 'salen' : 'entran'} ${op.litros} L`;
        return { id: op.id, fecha: op.fecha, texto };
      }));
      if (ops.some(op => op.productoEnologicoId)) {
        this.api.getPage<{ id: number; nombre: string; unidad: string }>('productos-enologicos', 0, 500).subscribe(pp => pintar(pp.content));
      } else {
        pintar([]);
      }
    });
  }

  closeForm() { this.showForm.set(false); }

  guardar() {
    if (this.guardando()) return;
    this.guardando.set(true);
    const obs = this.editing()
      ? this.api.put<Barrica>(`barricas/${this.editId}`, this.form, this.editVersion)
      : this.api.post<Barrica>('barricas', this.form);
    obs.pipe(finalize(() => this.guardando.set(false))).subscribe({
      next: () => { this.closeForm(); this.load(this.currentPage()); },
      error: err => this.errorForm.set(mensajeError(err, 'No se pudo guardar')),
    });
  }

  async eliminar(id: number) {
    const nombre = this.items().find(x => x.id === id)?.nombre;
    const mensaje = `¿Eliminar el recipiente${nombre ? ` «${nombre}»` : ''}? No se puede deshacer.`;
    if (!(await this.confirmacion.pedir(mensaje, { aceptar: 'Eliminar', peligro: true }))) return;
    this.api.delete(`barricas/${id}`).subscribe({
      next: () => { this.errorListado.set(null); this.load(this.currentPage()); },
      error: err => this.errorListado.set(mensajeError(err, 'No se pudo eliminar')),
    });
  }
}
