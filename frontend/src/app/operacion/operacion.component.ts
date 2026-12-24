import { Component, WritableSignal, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { ActivatedRoute } from '@angular/router';
import { SiAdminDirective } from '../auth/si-admin.directive';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';
import { ConfirmacionService } from '../shared/confirmacion.service';
import { CatalogoOpcionesService } from '../shared/catalogo-opciones.service';
import { unidadProducto } from '../shared/stock';

interface Recipiente { id: number; nombre: string; tipoRecipiente: string; capacidad: number; cantidad: number; vinoId: number | null; }
interface Vino { id: number; nombre: string; }
interface Destino { barricaId: number | null; litros: number | null; }
/** Recipientes en los que se añaden productos enológicos (el backend rechaza las tinas). */
const TRATABLES: Record<string, string> = { BARRICA: 'Barrica', DEPOSITO: 'Depósito' };
type Modo = 'TRASIEGO' | 'RELLENO' | 'MERMA' | 'COUPAGE' | 'TRATAMIENTO';
interface Producto { id: number; nombre: string; cantidad: number; unidad: string; fechaCaducidad: string | null; }
interface Operacion {
  id: number; tipo: string; fecha: string; usuario: string; barricaOrigenId: number | null; vinoId: number | null;
  litros: number; mermaLitros: number; destinos: { barricaId: number; litros: number }[];
  origenes: { barricaId: number; litros: number }[];
  productoEnologicoId: number | null; cantidadProducto: number | null; dosis: number | null;
  observaciones: string | null; tareaId: number | null;
}

function lineasVacias(n: number): { barricaId: number | null; litros: number | null }[] {
  return Array.from({ length: n }, () => ({ barricaId: null, litros: null }));
}

/** Suma con milésimas (los litros tienen escala 3) sin arrastrar errores de coma flotante. */
export function sumarLitros(valores: (number | null)[]): number {
  return Math.round(valores.reduce<number>((t, v) => t + (Number(v) || 0) * 1000, 0)) / 1000;
}

/**
 * Operaciones de bodega: trasiego (pasar el vino a otros recipientes, con merma), relleno (completar recipientes del
 * mismo vino) y merma (vino perdido). Debajo, el historial. Desde el escáner: {@code ?origen=ID} para trasegar,
 * {@code ?accion=relleno&destino=ID} para rellenar ese recipiente y {@code ?accion=merma&origen=ID}.
 */
@Component({
  selector: 'app-operacion',
  standalone: true,
  imports: [CampoValidadoDirective, DatePipe, FormsModule, SiAdminDirective],
  template: `
    <div class="card" *siAdmin>
      <h2>Operaciones de bodega</h2>
      <div class="chips" role="group" aria-label="Operación" data-guia="operaciones-modos">
        @for (m of modos; track m.valor) {
          <button type="button" class="chip" [class.active]="modo() === m.valor" [attr.aria-pressed]="modo() === m.valor"
                  (click)="elegirModo(m.valor)">{{ m.nombre }}</button>
        }
      </div>
      <p class="ayuda">{{ ayuda() }}</p>

      @if (modo() === 'COUPAGE') {
      <form ngNativeValidate (ngSubmit)="mezclar()">
        <fieldset class="destinos">
          <legend>Vino resultante</legend>
          <div class="form-group">
            <label for="coupage-vino">Vino *</label>
            <select id="coupage-vino" [(ngModel)]="vinoExistenteId" (ngModelChange)="tocar()" name="vino">
              <option [ngValue]="null">Nuevo vino…</option>
              @for (v of vinos(); track v.id) { <option [ngValue]="v.id">{{ v.nombre }}</option> }
            </select>
          </div>
          @if (vinoExistenteId === null) {
            <div class="form-row">
              <div class="form-group">
                <label for="coupage-nombre">Nombre del vino nuevo *</label>
                <input id="coupage-nombre" [(ngModel)]="nuevoNombre" name="nombre" required maxlength="255" placeholder="Coupage 2025">
              </div>
              <div class="form-group">
                <label for="coupage-tipoVino">Tipo de vino</label>
                <select id="coupage-tipoVino" [(ngModel)]="nuevoTipoVinoId" name="tipoVino">
                  <option [ngValue]="null">-</option>
                  @for (t of tiposVino(); track t.id) { <option [ngValue]="t.id">{{ t.nombre }}</option> }
                </select>
              </div>
            </div>
          }
        </fieldset>

        <fieldset class="destinos">
          <legend>Vinos que se mezclan</legend>
          @for (d of coupageOrigenes(); track $index; let i = $index) {
            <div class="destino">
              <div class="form-group">
                <label [for]="'coupage-origen-' + i">Recipiente *</label>
                <select [id]="'coupage-origen-' + i" [(ngModel)]="d.barricaId" (ngModelChange)="tocar()" [name]="'origen-' + i" required>
                  <option [ngValue]="null">-- Recipiente con vino --</option>
                  @for (r of posiblesOrigenesCoupage(i); track r.id) {
                    <option [ngValue]="r.id">{{ r.nombre }} · {{ r.cantidad }} L · {{ nombreVino(r.vinoId) }}</option>
                  }
                </select>
              </div>
              <div class="form-group litros">
                <label [for]="'coupage-origen-litros-' + i">Litros *</label>
                <input [id]="'coupage-origen-litros-' + i" type="number" min="0.001" step="0.001" [attr.max]="maxOrigen(d)"
                       [(ngModel)]="d.litros" (ngModelChange)="tocar()" [name]="'origen-litros-' + i" required>
              </div>
              @if (coupageOrigenes().length > 2) {
                <button type="button" class="btn btn-secondary btn-sm quitar" (click)="quitarLinea(coupageOrigenes, i)"
                        [attr.aria-label]="'Quitar el origen ' + (i + 1)">Quitar</button>
              }
            </div>
          }
          <button type="button" class="btn btn-secondary btn-sm" (click)="nuevaLinea(coupageOrigenes)">+ Otro recipiente</button>
          @if (mezcla().length) {
            <ul class="mezcla" aria-label="Composición de la mezcla">
              @for (c of mezcla(); track c.vinoId) {
                <li><span>{{ nombreVino(c.vinoId) }}</span><span>{{ c.litros }} L · {{ c.porcentaje }} %</span></li>
              }
            </ul>
          }
        </fieldset>

        <fieldset class="destinos">
          <legend>Destinos</legend>
          @for (d of coupageDestinos(); track $index; let i = $index) {
            <div class="destino">
              <div class="form-group">
                <label [for]="'coupage-destino-' + i">Recipiente *</label>
                <select [id]="'coupage-destino-' + i" [(ngModel)]="d.barricaId" (ngModelChange)="tocar()" [name]="'cdestino-' + i" required>
                  <option [ngValue]="null">-- Destino --</option>
                  @for (r of posiblesDestinosCoupage(i); track r.id) {
                    <option [ngValue]="r.id">{{ r.nombre }} · libre {{ libre(r) }} L{{ r.vinoId ? ' · ' + nombreVino(r.vinoId) : ' · vacío' }}</option>
                  }
                </select>
              </div>
              <div class="form-group litros">
                <label [for]="'coupage-destino-litros-' + i">Litros *</label>
                <input [id]="'coupage-destino-litros-' + i" type="number" min="0.001" step="0.001" [attr.max]="maxDestino(d)"
                       [(ngModel)]="d.litros" (ngModelChange)="tocar()" [name]="'cdestino-litros-' + i" required>
              </div>
              @if (coupageDestinos().length > 1) {
                <button type="button" class="btn btn-secondary btn-sm quitar" (click)="quitarLinea(coupageDestinos, i)"
                        [attr.aria-label]="'Quitar el destino ' + (i + 1)">Quitar</button>
              }
            </div>
          }
          <div class="acciones-destinos">
            <button type="button" class="btn btn-secondary btn-sm" (click)="nuevaLinea(coupageDestinos)">+ Otro destino</button>
            @if (coupageDestinos().length === 1) {
              <button type="button" class="btn btn-secondary btn-sm" (click)="todoAlDestino()">Poner todo en el destino</button>
            }
          </div>
        </fieldset>

        <div class="form-group">
          <label for="coupage-observaciones">Observaciones</label>
          <input id="coupage-observaciones" maxlength="500" [(ngModel)]="observaciones" name="observaciones">
        </div>

        <p class="resumen" [class.excede]="!cuadraCoupage()" role="status">
          Salen {{ totalOrigenes() }} L de los recipientes y entran {{ totalDestinos() }} L en los destinos.
          @if (mezcla().length < 2) { Elige al menos dos vinos distintos. }
          @else if (!cuadraCoupage()) { Deben coincidir (la merma se apunta aparte). }
        </p>

        @if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }
        @if (aviso()) { <div class="alert alert-success" role="status">{{ aviso() }}</div> }

        <button type="submit" class="btn btn-primary" [disabled]="guardando() || !cuadraCoupage()">
          {{ guardando() ? 'Guardando…' : 'Mezclar' }}
        </button>
      </form>
      } @else if (modo() === 'TRATAMIENTO') {
      <form ngNativeValidate (ngSubmit)="tratar()">
        <div class="form-row">
          <div class="form-group">
            <label for="tratamiento-producto">Producto enológico *</label>
            <select id="tratamiento-producto" [(ngModel)]="productoId" (ngModelChange)="tocar()" name="producto" required>
              <option [ngValue]="null">-- Producto --</option>
              @for (p of productos(); track p.id) {
                <option [ngValue]="p.id" [disabled]="caducado(p)">{{ p.nombre }} · {{ p.cantidad }} {{ simbolo(p.unidad) }}{{ caducado(p) ? ' · caducado' : '' }}</option>
              }
            </select>
          </div>
          <div class="form-group litros">
            <label for="tratamiento-dosis">Dosis ({{ base() }}/hL) *</label>
            <input id="tratamiento-dosis" type="number" min="0.001" step="0.001" [(ngModel)]="dosis" (ngModelChange)="tocar()" name="dosis" required>
          </div>
        </div>
        <fieldset class="destinos">
          <legend>Barricas y depósitos que se tratan</legend>
          <div class="acciones-destinos" style="margin-bottom:6px">
            <button type="button" class="btn btn-secondary btn-sm" (click)="marcarTodos(true)">Todos</button>
            <button type="button" class="btn btn-secondary btn-sm" (click)="marcarTodos(false)">Ninguno</button>
          </div>
          @for (r of tratables(); track r.id) {
            <label class="check">
              <input type="checkbox" [checked]="tratados().has(r.id)" (change)="alternar(r.id)">
              <span>{{ r.nombre }} · {{ nombreTratable(r) }} · {{ r.cantidad }} L · {{ nombreVino(r.vinoId) }}</span>
              @if (tratados().has(r.id) && dosisPara(r) !== null) { <span class="dosis">{{ dosisPara(r) }} {{ simboloProducto() }}</span> }
            </label>
          } @empty {
            <p class="ayuda">No hay barricas ni depósitos con vino.</p>
          }
        </fieldset>
        <div class="form-group">
          <label for="tratamiento-observaciones">Observaciones</label>
          <input id="tratamiento-observaciones" maxlength="500" [(ngModel)]="observaciones" name="observaciones" placeholder="Sulfitado, clarificación…">
        </div>
        @if (producto(); as p) {
          <p class="resumen" [class.excede]="totalTratamiento() > p.cantidad" role="status">
            Se gastan {{ totalTratamiento() }} {{ simbolo(p.unidad) }} de {{ p.cantidad }} {{ simbolo(p.unidad) }} en {{ tratados().size }} recipientes.
            @if (totalTratamiento() > p.cantidad) { No hay bastante producto. }
          </p>
        }
        @if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }
        @if (aviso()) { <div class="alert alert-success" role="status">{{ aviso() }}</div> }
        <button type="submit" class="btn btn-primary"
                [disabled]="guardando() || !producto() || !tratados().size || totalTratamiento() > (producto()?.cantidad ?? 0)">
          {{ guardando() ? 'Guardando…' : 'Tratar' }}
        </button>
      </form>
      } @else {
      <form ngNativeValidate (ngSubmit)="trasegar()">
        <div class="form-group">
          <label for="trasiego-origen">{{ modo() === 'MERMA' ? 'Recipiente' : 'Origen' }} *</label>
          <select id="trasiego-origen" [ngModel]="origenId()" (ngModelChange)="elegirOrigen($event)" name="origen" required>
            <option [ngValue]="null">-- Seleccione el recipiente con vino --</option>
            @for (r of posiblesOrigenes(); track r.id) {
              <option [ngValue]="r.id">{{ r.nombre }} · {{ r.cantidad }} L · {{ nombreVino(r.vinoId) }}</option>
            }
          </select>
        </div>

        @if (modo() !== 'MERMA') {
          <fieldset class="destinos">
            <legend>{{ modo() === 'RELLENO' ? 'Recipientes que se rellenan' : 'Destinos' }}</legend>
            @for (d of destinos(); track $index; let i = $index) {
              <div class="destino">
                <div class="form-group">
                  <label [for]="'trasiego-destino-' + i">Recipiente *</label>
                  <select [id]="'trasiego-destino-' + i" [(ngModel)]="d.barricaId" (ngModelChange)="tocar()" [name]="'destino-' + i" required>
                    <option [ngValue]="null">-- Destino --</option>
                    @for (r of posiblesDestinos(i); track r.id) {
                      <option [ngValue]="r.id">{{ r.nombre }} · {{ modo() === 'RELLENO' ? 'faltan' : 'libre' }} {{ libre(r) }} L{{ r.vinoId ? ' · ' + nombreVino(r.vinoId) : ' · vacío' }}</option>
                    }
                  </select>
                </div>
                <div class="form-group litros">
                  <label [for]="'trasiego-litros-' + i">Litros *</label>
                  <input [id]="'trasiego-litros-' + i" type="number" min="0.001" step="0.001" [attr.max]="maxDestino(d)"
                         [(ngModel)]="d.litros" (ngModelChange)="tocar()" [name]="'litros-' + i" required>
                </div>
                @if (destinos().length > 1) {
                  <button type="button" class="btn btn-secondary btn-sm quitar" (click)="quitarDestino(i)"
                          [attr.aria-label]="'Quitar el destino ' + (i + 1)">Quitar</button>
                }
              </div>
            }
            <div class="acciones-destinos">
              <button type="button" class="btn btn-secondary btn-sm" (click)="nuevoDestino()">+ Otro recipiente</button>
              @if (modo() === 'RELLENO') {
                <button type="button" class="btn btn-secondary btn-sm" (click)="completarHastaArriba()" [disabled]="!origen()">Completar hasta arriba</button>
              }
            </div>
          </fieldset>
        }

        <div class="form-row">
          @if (modo() !== 'RELLENO') {
            <div class="form-group">
              <label for="trasiego-merma">{{ modo() === 'MERMA' ? 'Litros perdidos *' : 'Merma (L)' }}</label>
              <input id="trasiego-merma" type="number" min="0" step="0.001" [(ngModel)]="merma" (ngModelChange)="tocar()" name="merma"
                     [required]="modo() === 'MERMA'" [attr.min]="modo() === 'MERMA' ? 0.001 : 0">
            </div>
          }
          <div class="form-group">
            <label for="trasiego-observaciones">Observaciones</label>
            <input id="trasiego-observaciones" maxlength="500" [(ngModel)]="observaciones" name="observaciones"
                   [placeholder]="modo() === 'MERMA' ? 'Evaporación, derrame…' : ''">
          </div>
        </div>

        @if (origen(); as o) {
          <p class="resumen" [class.excede]="saca() > o.cantidad" role="status">
            Salen {{ saca() }} L de {{ o.cantidad }} L.
            @if (saca() > o.cantidad) { Sobran {{ redondear(saca() - o.cantidad) }} L: no hay tanto vino. }
            @else if (saca() === o.cantidad) { El recipiente queda vacío. }
            @else { Quedan {{ redondear(o.cantidad - saca()) }} L en {{ o.nombre }}. }
          </p>
        }

        @if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }
        @if (aviso()) { <div class="alert alert-success" role="status">{{ aviso() }}</div> }

        <button type="submit" class="btn btn-primary" [disabled]="!origen() || guardando() || saca() > (origen()?.cantidad ?? 0)">
          {{ guardando() ? 'Guardando…' : textoBoton() }}
        </button>
      </form>
      }
    </div>

    <div class="card">
      <h2 data-guia="operaciones-historial">Historial de operaciones</h2>
      <div class="table-responsive"><table>
        <thead><tr><th>Fecha</th><th>Operación</th><th>Origen</th><th>Destinos</th><th>Vino</th><th>Merma</th><th>Usuario</th></tr></thead>
        <tbody>
          @for (op of historial(); track op.id) {
            <tr>
              <td>{{ op.fecha | date:'short' }}</td>
              <td>{{ nombreModo(op.tipo) }}@if (op.productoEnologicoId) { <div class="detalle">{{ nombreProducto(op.productoEnologicoId) }} · {{ op.cantidadProducto }} {{ simboloDe(op.productoEnologicoId) }} ({{ op.dosis }}/hL)</div> }</td>
              <td>@if (op.origenes.length) { @for (o of op.origenes; track $index) { <div>{{ nombreRecipiente(o.barricaId) }} · {{ o.litros }} L</div> } } @else { {{ nombreRecipiente(op.barricaOrigenId) }} }</td>
              <td>@for (d of op.destinos; track $index) { <div>{{ nombreRecipiente(d.barricaId) }} · {{ d.litros }} L</div> } @empty { - }</td>
              <td>{{ nombreVino(op.vinoId) }}</td>
              <td>{{ op.mermaLitros > 0 ? op.mermaLitros + ' L' : '-' }}</td>
              <td>{{ op.usuario }}{{ op.tareaId ? ' (tarea #' + op.tareaId + ')' : '' }}</td>
            </tr>
          } @empty {
            <tr><td colspan="7" style="text-align:center; color:#888">Aún no hay operaciones.</td></tr>
          }
        </tbody>
      </table></div>
    </div>
  `,
  styles: [`
    .ayuda { color: #666; font-size: 13px; margin: 6px 0 14px; }
    .destinos { border: 1px solid #e0e0e0; border-radius: 6px; padding: 8px 12px 12px; margin: 0 0 12px; }
    .destinos legend { font-weight: 600; padding: 0 4px; }
    .destino { display: grid; grid-template-columns: 1fr 120px auto; gap: 8px; align-items: end; }
    .destino .form-group { margin-bottom: 8px; }
    .quitar { margin-bottom: 8px; }
    .acciones-destinos { display: flex; gap: 8px; flex-wrap: wrap; }
    .resumen { font-size: 14px; margin: 4px 0 12px; }
    .mezcla { list-style: none; margin: 10px 0 0; padding: 8px 0 0; border-top: 1px dashed #ddd; }
    .check { display: flex; gap: 8px; align-items: center; padding: 4px 0; font-weight: normal; }
    .check input { width: auto; flex: none; margin: 0; }
    .check .dosis { margin-left: auto; color: #555; font-size: 13px; }
    .detalle { font-size: 12px; color: #666; }
    .mezcla li { display: flex; justify-content: space-between; gap: 12px; font-size: 14px; }
    .resumen.excede { color: #c62828; font-weight: 600; }
    @media (max-width: 600px) { .destino { grid-template-columns: 1fr 90px; } .quitar { grid-column: 1 / -1; justify-self: start; } }
  `]
})
export class OperacionComponent {
  private readonly api = inject(ApiService);
  private readonly confirmacion = inject(ConfirmacionService);

  readonly modos: { valor: Modo; nombre: string }[] = [
    { valor: 'TRASIEGO', nombre: 'Trasiego' }, { valor: 'RELLENO', nombre: 'Relleno' }, { valor: 'MERMA', nombre: 'Merma' },
    { valor: 'COUPAGE', nombre: 'Coupage' }, { valor: 'TRATAMIENTO', nombre: 'Tratamiento' },
  ];
  readonly modo = signal<Modo>('TRASIEGO');
  readonly recipientes = signal<Recipiente[]>([]);
  readonly vinos = signal<Vino[]>([]);
  readonly historial = signal<Operacion[]>([]);
  readonly origenId = signal<number | null>(null);
  readonly destinos = signal<Destino[]>([{ barricaId: null, litros: null }]);
  readonly guardando = signal(false);
  readonly error = signal<string | null>(null);
  readonly aviso = signal<string | null>(null);
  /** Merma del trasiego, o litros perdidos en el modo MERMA. */
  merma: number | null = null;
  observaciones = '';
  /** Cambia con cada edición de litros o destinos: recalcula el resumen (los destinos se editan en su sitio). */
  private readonly version = signal(0);

  readonly conVino = computed(() => this.recipientes().filter(r => r.vinoId !== null && r.cantidad > 0));
  readonly origen = computed(() => this.recipientes().find(r => r.id === this.origenId()) ?? null);
  readonly saca = computed(() => {
    this.version();
    if (this.modo() === 'MERMA') return sumarLitros([this.merma]);
    return sumarLitros([...this.destinos().map(d => d.litros), this.modo() === 'TRASIEGO' ? this.merma : null]);
  });
  readonly ayuda = computed(() => ({
    TRASIEGO: 'Pasa el vino de un recipiente a otros. Cada destino debe estar vacío o tener el mismo vino.',
    RELLENO: 'Completa recipientes que han perdido vino (evaporación) con el mismo vino de otro.',
    MERMA: 'Apunta el vino perdido de un recipiente: evaporación, derrame o posos.',
    COUPAGE: 'Mezcla vino de varios recipientes en un vino nuevo (o uno ya existente). Los destinos deben estar vacíos o tener ese vino.',
    TRATAMIENTO: 'Añade un producto enológico a una o varias barricas o depósitos: la cantidad sale de los litros de cada uno y la dosis por hectolitro.',
  })[this.modo()]);
  readonly textoBoton = computed(() => ({ TRASIEGO: 'Trasegar', RELLENO: 'Rellenar', MERMA: 'Apuntar merma', COUPAGE: 'Mezclar', TRATAMIENTO: 'Tratar' })[this.modo()]);

  // Tratamiento
  readonly productos = signal<Producto[]>([]);
  readonly tratables = computed(() => this.conVino().filter(r => r.tipoRecipiente in TRATABLES));
  readonly tratados = signal<Set<number>>(new Set());
  productoId: number | null = null;
  dosis: number | null = null;
  readonly producto = computed(() => { this.version(); return this.productos().find(p => p.id === this.productoId) ?? null; });
  readonly base = computed(() => unidadProducto(this.producto()?.unidad).base);
  readonly simboloProducto = computed(() => unidadProducto(this.producto()?.unidad).simbolo);
  readonly totalTratamiento = computed(() => {
    this.version();
    return sumarLitros(this.tratables().filter(r => this.tratados().has(r.id)).map(r => this.dosisPara(r)));
  });

  // Coupage
  readonly tiposVino = inject(CatalogoOpcionesService).opciones('tipos-vino');
  readonly coupageOrigenes = signal<Destino[]>(lineasVacias(2));
  readonly coupageDestinos = signal<Destino[]>(lineasVacias(1));
  vinoExistenteId: number | null = null;
  nuevoNombre = '';
  nuevoTipoVinoId: number | null = null;
  readonly totalOrigenes = computed(() => { this.version(); return sumarLitros(this.coupageOrigenes().map(d => d.litros)); });
  readonly totalDestinos = computed(() => { this.version(); return sumarLitros(this.coupageDestinos().map(d => d.litros)); });
  /** Litros y porcentaje de cada vino en la mezcla, calculados en vivo según los recipientes de origen. */
  readonly mezcla = computed(() => {
    this.version();
    const porVino = new Map<number, number>();
    for (const d of this.coupageOrigenes()) {
      const vino = this.recipientes().find(r => r.id === d.barricaId)?.vinoId;
      if (vino == null || !d.litros) continue;
      porVino.set(vino, sumarLitros([porVino.get(vino) ?? 0, d.litros]));
    }
    const total = sumarLitros([...porVino.values()]);
    return [...porVino].map(([vinoId, litros]) => ({ vinoId, litros, porcentaje: Math.round(litros * 1000 / total) / 10 }))
      .sort((a, b) => b.litros - a.litros);
  });
  readonly cuadraCoupage = computed(() => this.mezcla().length >= 2 && this.totalOrigenes() > 0
    && this.totalOrigenes() === this.totalDestinos());

  constructor() {
    const params = inject(ActivatedRoute).snapshot.queryParamMap;
    const accion = (params.get('accion') ?? '').toUpperCase();
    if (accion === 'RELLENO' || accion === 'MERMA') this.modo.set(accion);
    const origen = Number(params.get('origen')) || null;
    const destino = Number(params.get('destino')) || null;
    if (destino !== null) this.destinos.set([{ barricaId: destino, litros: null }]);
    this.cargar(origen);
  }

  cargar(origen: number | null = this.origenId()) {
    this.api.getPage<Recipiente>('barricas', 0, 1000).subscribe(p => {
      this.recipientes.set(p.content);
      if (origen !== null && p.content.some(r => r.id === origen)) this.origenId.set(origen);
    });
    this.api.getPage<Vino>('vinos', 0, 500).subscribe(p => this.vinos.set(p.content));
    this.api.getPage<Operacion>('operaciones', 0, 20).subscribe(p => this.historial.set(p.content));
    this.api.getPage<Producto>('productos-enologicos', 0, 500).subscribe(p => this.productos.set(p.content));
  }

  nombreModo(tipo: string): string { return this.modos.find(m => m.valor === tipo)?.nombre ?? tipo; }

  nombreVino(id: number | null): string {
    if (id === null) return '-';
    return this.vinos().find(v => v.id === id)?.nombre ?? `#${id}`;
  }

  nombreRecipiente(id: number | null): string {
    if (id === null) return '-';
    return this.recipientes().find(r => r.id === id)?.nombre ?? `#${id}`;
  }

  nombreTratable(r: Recipiente): string { return TRATABLES[r.tipoRecipiente]; }

  libre(r: Recipiente): number { return this.redondear(r.capacidad - r.cantidad); }
  redondear(n: number): number { return Math.round(n * 1000) / 1000; }

  /** En un relleno que llega del escáner con el destino ya elegido, solo valen orígenes con su mismo vino. */
  posiblesOrigenes(): Recipiente[] {
    if (this.modo() !== 'RELLENO') return this.conVino();
    const vino = this.recipientes().find(r => r.id === this.destinos()[0]?.barricaId)?.vinoId;
    const elegidos = this.destinos().map(d => d.barricaId);
    return this.conVino().filter(r => !elegidos.includes(r.id) && (vino === undefined || vino === null || r.vinoId === vino));
  }

  /**
   * Destinos posibles para la línea {@code i}: ni el origen ni los ya elegidos en otras líneas, con sitio libre; en un
   * trasiego, vacíos o con el mismo vino, y en un relleno, solo con el mismo vino.
   */
  posiblesDestinos(i: number): Recipiente[] {
    const o = this.origen();
    const elegidos = this.destinos().filter((_, j) => j !== i).map(d => d.barricaId);
    const relleno = this.modo() === 'RELLENO';
    return this.recipientes().filter(r => r.id !== o?.id && !elegidos.includes(r.id) && this.libre(r) > 0
      && (relleno ? r.cantidad > 0 && (!o || r.vinoId === o.vinoId) : r.cantidad === 0 || r.vinoId === o?.vinoId));
  }

  maxDestino(d: Destino): number | null {
    const r = this.recipientes().find(x => x.id === d.barricaId);
    return r ? this.libre(r) : null;
  }

  elegirModo(modo: Modo) {
    this.modo.set(modo);
    this.limpiar();
  }

  elegirOrigen(id: number | null) {
    this.origenId.set(id);
    // En un relleno se conservan los recipientes ya elegidos (el que llega del escáner); en un trasiego dependen del vino.
    if (this.modo() !== 'RELLENO') this.destinos.set([{ barricaId: null, litros: null }]);
    this.merma = null;
    this.error.set(null);
    this.tocar();
  }

  /** Relleno: cada recipiente elegido recibe lo que le falta para llenarse. */
  completarHastaArriba() {
    this.destinos.update(ds => ds.map(d => {
      const r = this.recipientes().find(x => x.id === d.barricaId);
      return r ? { ...d, litros: this.libre(r) } : d;
    }));
    this.tocar();
  }

  nuevoDestino() { this.destinos.update(ds => [...ds, { barricaId: null, litros: null }]); }
  quitarDestino(i: number) { this.destinos.update(ds => ds.filter((_, j) => j !== i)); this.tocar(); }
  tocar() { this.version.update(v => v + 1); }

  /** Recipientes ya usados en el coupage, salvo la línea que se edita. */
  private usadosCoupage(lista: Destino[], i: number): (number | null)[] {
    return [...this.coupageOrigenes(), ...this.coupageDestinos()].filter(d => d !== lista[i]).map(d => d.barricaId);
  }

  posiblesOrigenesCoupage(i: number): Recipiente[] {
    const usados = this.usadosCoupage(this.coupageOrigenes(), i);
    return this.conVino().filter(r => !usados.includes(r.id));
  }

  /** Destinos del coupage: vacíos, o con el vino existente que se completa; con sitio libre. */
  posiblesDestinosCoupage(i: number): Recipiente[] {
    const usados = this.usadosCoupage(this.coupageDestinos(), i);
    return this.recipientes().filter(r => !usados.includes(r.id) && this.libre(r) > 0
      && (r.cantidad === 0 || (this.vinoExistenteId !== null && r.vinoId === this.vinoExistenteId)));
  }

  maxOrigen(d: Destino): number | null {
    return this.recipientes().find(x => x.id === d.barricaId)?.cantidad ?? null;
  }

  nuevaLinea(lista: WritableSignal<Destino[]>) { lista.update(ds => [...ds, { barricaId: null, litros: null }]); }
  quitarLinea(lista: WritableSignal<Destino[]>, i: number) { lista.update(ds => ds.filter((_, j) => j !== i)); this.tocar(); }

  todoAlDestino() {
    this.coupageDestinos.update(([d]) => [{ ...d, litros: this.totalOrigenes() }]);
    this.tocar();
  }

  simbolo(u: string | null | undefined): string { return unidadProducto(u).simbolo; }
  /** Caducado si la fecha ya pasó (caduca hoy: aún vale, como en el backend). Fecha local, no UTC. */
  caducado(p: Producto): boolean { return !!p.fechaCaducidad && p.fechaCaducidad < new Date().toLocaleDateString('sv'); }
  nombreProducto(id: number): string { return this.productos().find(p => p.id === id)?.nombre ?? `#${id}`; }
  simboloDe(id: number): string { return this.simbolo(this.productos().find(p => p.id === id)?.unidad); }

  /** Producto para un recipiente: litros / 100 × dosis (en la unidad base), pasado a la unidad del producto. */
  dosisPara(r: Recipiente): number | null {
    const p = this.producto();
    if (!p || !this.dosis) return null;
    const factor = p.unidad === 'KILOGRAMO' || p.unidad === 'LITRO' ? 1000 : 1;
    return Math.round(r.cantidad * this.dosis * 1000 / (100 * factor)) / 1000;
  }

  alternar(id: number) {
    this.tratados.update(s => { const n = new Set(s); n.has(id) ? n.delete(id) : n.add(id); return n; });
  }

  marcarTodos(todos: boolean) { this.tratados.set(new Set(todos ? this.tratables().map(r => r.id) : [])); }

  async tratar() {
    const p = this.producto();
    if (!p || !this.tratados().size) return;
    const mensaje = `¿Tratar ${this.tratados().size} recipientes con ${this.totalTratamiento()} ${this.simbolo(p.unidad)} de ${p.nombre}`
      + ` (${this.dosis} ${this.base()}/hL)?`;
    if (!(await this.confirmacion.pedir(mensaje, { aceptar: 'Tratar' }))) return;
    this.enviar('TRATAMIENTO', 'operaciones/tratamiento', {
      barricaIds: [...this.tratados()], productoEnologicoId: p.id, dosis: this.dosis,
      observaciones: this.observaciones || null,
    });
  }

  async mezclar() {
    if (!this.cuadraCoupage()) return;
    const nombreVino = this.vinoExistenteId !== null ? this.nombreVino(this.vinoExistenteId) : this.nuevoNombre.trim();
    const partes = this.mezcla().map(c => `${c.porcentaje} % ${this.nombreVino(c.vinoId)}`).join(', ');
    const mensaje = `¿Mezclar ${this.totalOrigenes()} L (${partes}) en ${nombreVino}?`;
    if (!(await this.confirmacion.pedir(mensaje, { aceptar: 'Mezclar' }))) return;
    const lineas = (ds: Destino[]) => ds.map(d => ({ barricaId: d.barricaId, litros: d.litros }));
    const vino = this.vinoExistenteId !== null
      ? { id: this.vinoExistenteId }
      : { nombre: this.nuevoNombre.trim(), tipoVinoId: this.nuevoTipoVinoId };
    this.enviar('COUPAGE', 'operaciones/coupage', {
      vino, origenes: lineas(this.coupageOrigenes()), destinos: lineas(this.coupageDestinos()),
      observaciones: this.observaciones || null,
    });
  }

  /** Envía la operación del modo elegido (trasiego, relleno o merma) tras confirmarla. */
  async trasegar() {
    const o = this.origen();
    if (!o) return;
    const modo = this.modo() as Exclude<Modo, 'COUPAGE' | 'TRATAMIENTO'>;
    const destinos = this.destinos().map(d => ({ barricaId: d.barricaId, litros: d.litros }));
    const lista = destinos.map(d => `${this.nombreRecipiente(d.barricaId)} (${d.litros} L)`).join(', ');
    const total = sumarLitros(destinos.map(d => d.litros));
    const mensaje = {
      TRASIEGO: `¿Trasegar ${total} L de ${o.nombre} a ${lista}?` + (this.merma ? ` Merma: ${this.merma} L.` : ''),
      RELLENO: `¿Rellenar ${lista} con ${total} L de ${o.nombre}?`,
      MERMA: `¿Dar por perdidos ${this.merma} L de ${o.nombre}?`,
    }[modo];
    if (!(await this.confirmacion.pedir(mensaje, { aceptar: this.textoBoton() }))) return;
    const observaciones = this.observaciones || null;
    const [ruta, cuerpo] = {
      TRASIEGO: ['operaciones/trasiego', { barricaOrigenId: o.id, destinos, mermaLitros: this.merma || null, observaciones }],
      RELLENO: ['operaciones/relleno', { barricaOrigenId: o.id, destinos, observaciones }],
      MERMA: ['operaciones/merma', { barricaId: o.id, litros: this.merma, observaciones }],
    }[modo] as [string, object];
    this.enviar(modo, ruta, cuerpo);
  }

  private enviar(modo: Modo, ruta: string, cuerpo: object) {
    this.guardando.set(true);
    this.error.set(null);
    this.aviso.set(null);
    this.api.post<Operacion | Operacion[]>(ruta, cuerpo).subscribe({
      next: res => {
        const op = Array.isArray(res) ? res[0] : res;
        this.guardando.set(false);
        this.aviso.set(`${modo === 'MERMA' ? 'Merma apuntada' : this.nombreModo(modo) + ' hecho'} (operación #${op.id}).`);
        this.limpiar();
        this.cargar(null);
      },
      error: err => {
        this.guardando.set(false);
        this.error.set(mensajeError(err, 'No se pudo guardar la operación'));
      },
    });
  }

  private limpiar() {
    this.origenId.set(null);
    this.destinos.set([{ barricaId: null, litros: null }]);
    this.merma = null;
    this.observaciones = '';
    this.coupageOrigenes.set(lineasVacias(2));
    this.coupageDestinos.set(lineasVacias(1));
    this.tratados.set(new Set());
    this.productoId = null;
    this.dosis = null;
    this.vinoExistenteId = null;
    this.nuevoNombre = '';
    this.nuevoTipoVinoId = null;
    this.error.set(null);
    this.tocar();
  }
}
