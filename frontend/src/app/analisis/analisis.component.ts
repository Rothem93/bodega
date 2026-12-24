import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../auth/auth.service';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';
import { ConfirmacionService } from '../shared/confirmacion.service';
import { FichaModalComponent } from '../shared/ficha-modal.component';
import { CatalogoOpcionesService } from '../shared/catalogo-opciones.service';
import { SiAdminDirective } from '../auth/si-admin.directive';

export type Parametro = 'PH' | 'ACIDEZ_TOTAL' | 'ACIDEZ_VOLATIL' | 'SO2_LIBRE' | 'SO2_TOTAL' | 'GRADO' | 'DENSIDAD'
  | 'TEMPERATURA' | 'AZUCARES_REDUCTORES' | 'ACIDO_MALICO';

/** Igual que {@code ParametroAnalisis} del backend: nombre, unidad y abreviatura para el listado. */
export const PARAMETROS: { valor: Parametro; nombre: string; corto: string; unidad: string }[] = [
  { valor: 'PH', nombre: 'pH', corto: 'pH', unidad: '' },
  { valor: 'ACIDEZ_TOTAL', nombre: 'Acidez total', corto: 'AT', unidad: 'g/L tartárico' },
  { valor: 'ACIDEZ_VOLATIL', nombre: 'Acidez volátil', corto: 'AV', unidad: 'g/L acético' },
  { valor: 'SO2_LIBRE', nombre: 'SO₂ libre', corto: 'SO₂ L', unidad: 'mg/L' },
  { valor: 'SO2_TOTAL', nombre: 'SO₂ total', corto: 'SO₂ T', unidad: 'mg/L' },
  { valor: 'GRADO', nombre: 'Grado alcohólico', corto: 'Grado', unidad: '% vol' },
  { valor: 'DENSIDAD', nombre: 'Densidad', corto: 'Dens.', unidad: 'g/mL' },
  { valor: 'TEMPERATURA', nombre: 'Temperatura', corto: 'T.ª', unidad: '°C' },
  { valor: 'AZUCARES_REDUCTORES', nombre: 'Azúcares reductores', corto: 'Azúc.', unidad: 'g/L' },
  { valor: 'ACIDO_MALICO', nombre: 'Ácido málico', corto: 'Málico', unidad: 'g/L' },
];

interface Recipiente { id: number; nombre: string; vinoId: number | null; }
interface Vino { id: number; nombre: string; tipoVinoId: number | null; }
interface FueraDeRango { parametro: Parametro; valor: number; minimo: number | null; maximo: number | null; }
export interface Analisis {
  id: number; barricaId: number; vinoId: number | null; fecha: string; origen: 'INTERNO' | 'LABORATORIO';
  laboratorio: string | null; tareaId: number | null; observaciones: string | null; usuario: string;
  valores: Partial<Record<Parametro, number>>; fueraDeRango: FueraDeRango[];
}
export interface Rango { id: number; tipoVinoId: number | null; parametro: Parametro; minimo: number | null; maximo: number | null; }

/** Serie de un parámetro para la gráfica: puntos ya escalados al SVG. */
interface Serie {
  parametro: Parametro; nombre: string; unidad: string; ultimo: number;
  puntos: { x: number; y: number; valor: number; fecha: string; fuera: boolean }[];
  banda: { y: number; alto: number } | null; linea: string;
}

const ANCHO = 240;
const ALTO = 64;
const MARGEN = 6;

/** Fecha de hoy en hora local (no UTC: a medianoche toISOString daría el día anterior o el siguiente). */
function hoy(): string { return new Date().toLocaleDateString('sv'); }

/**
 * Análisis de vino por recipiente: listado con filtro por recipiente, evolución de cada parámetro (con la banda del
 * rango de referencia) y alta. {@code ?barricaId=} filtra; {@code ?nueva=1&barricaId=&tareaId=} abre el alta (desde una
 * tarea de controles, que se completa al guardar). Los rangos de referencia los edita el administrador.
 */
@Component({
  selector: 'app-analisis',
  standalone: true,
  imports: [CampoValidadoDirective, DatePipe, FichaModalComponent, FormsModule, SiAdminDirective],
  template: `
    <div class="card">
      <div class="cabecera">
        <h2>Análisis</h2>
        <button *siAdmin class="btn btn-primary" data-guia="analisis-nuevo" (click)="nuevo()">+ Nuevo análisis</button>
      </div>
      <div class="form-group filtro" data-guia="analisis-filtro">
        <label for="analisis-filtro">Recipiente</label>
        <select id="analisis-filtro" [ngModel]="filtroBarrica()" (ngModelChange)="filtrar($event)" name="filtro">
          <option [ngValue]="null">Todos</option>
          @for (r of recipientes(); track r.id) { <option [ngValue]="r.id">{{ r.nombre }}</option> }
        </select>
      </div>
      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }

      @if (series().length) {
        <h3 class="seccion">Evolución</h3>
        <div class="graficas">
          @for (s of series(); track s.parametro) {
            <figure class="grafica">
              <figcaption><strong>{{ s.nombre }}</strong> · último {{ s.ultimo }} {{ s.unidad }}</figcaption>
              <svg [attr.viewBox]="'0 0 ' + ancho + ' ' + alto" role="img"
                   [attr.aria-label]="s.nombre + ': ' + s.puntos.length + ' análisis, el último ' + s.ultimo + ' ' + s.unidad">
                @if (s.banda) { <rect class="banda" x="0" [attr.y]="s.banda.y" [attr.width]="ancho" [attr.height]="s.banda.alto" rx="2"></rect> }
                <polyline class="linea" [attr.points]="s.linea"></polyline>
                @for (p of s.puntos; track $index) {
                  <circle [attr.cx]="p.x" [attr.cy]="p.y" r="4" [class.fuera]="p.fuera">
                    <title>{{ p.fecha | date:'dd/MM/yyyy' }}: {{ p.valor }} {{ s.unidad }}{{ p.fuera ? ' (fuera de rango)' : '' }}</title>
                  </circle>
                }
              </svg>
            </figure>
          }
        </div>
        <p class="ayuda">La franja gris es el rango de referencia; los puntos rojos están fuera de él.</p>
      }

      <div class="table-responsive"><table>
        <thead><tr><th>Fecha</th><th>Recipiente</th><th>Vino</th><th>Valores</th><th>Origen</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (a of items(); track a.id) {
            <tr>
              <td>{{ a.fecha | date:'dd/MM/yyyy' }}</td>
              <td>{{ nombreRecipiente(a.barricaId) }}</td>
              <td>{{ nombreVino(a.vinoId) }}</td>
              <td>
                @for (v of valoresDe(a); track v.parametro) {
                  <span class="valor" [class.fuera]="v.fuera">{{ v.corto }} {{ v.valor }}@if (v.fuera) { ⚠ }</span>
                }
                @if (a.fueraDeRango.length) { <div class="aviso-rango">Fuera de rango: {{ textoFuera(a) }}</div> }
                @if (a.observaciones) { <div class="detalle">{{ a.observaciones }}</div> }
              </td>
              <td>{{ a.origen === 'LABORATORIO' ? (a.laboratorio ?? 'Laboratorio') : 'Interno' }}@if (a.tareaId) { <div class="detalle">Tarea #{{ a.tareaId }}</div> }</td>
              <td style="white-space:nowrap">
                <button *siAdmin class="btn btn-secondary btn-sm" (click)="editar(a)">Editar</button>
                <button *siAdmin class="btn btn-danger btn-sm" (click)="eliminar(a)" style="margin-left:4px">Eliminar</button>
              </td>
            </tr>
          } @empty {
            <tr><td colspan="6" style="text-align:center; color:#888">No hay análisis.</td></tr>
          }
        </tbody>
      </table></div>
      @if (page() && page()!.totalPages > 1) {
        <div class="paginas">
          <button class="btn btn-secondary btn-sm" [disabled]="pagina() === 0" (click)="cargar(pagina() - 1)">Anterior</button>
          <span>{{ pagina() + 1 }} / {{ page()!.totalPages }}</span>
          <button class="btn btn-secondary btn-sm" [disabled]="pagina() >= page()!.totalPages - 1" (click)="cargar(pagina() + 1)">Siguiente</button>
        </div>
      }
    </div>

    <div class="card" *siAdmin>
      <div class="cabecera">
        <h2 data-guia="analisis-rangos">Rangos de referencia</h2>
        <button class="btn btn-secondary" (click)="nuevoRango()">+ Nuevo rango</button>
      </div>
      <p class="ayuda">Un rango de un tipo de vino sustituye al general para ese tipo. Sin mínimo o sin máximo: sin límite por ese lado.</p>
      <div class="table-responsive"><table>
        <thead><tr><th>Parámetro</th><th>Tipo de vino</th><th>Mínimo</th><th>Máximo</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (r of rangos(); track r.id) {
            <tr>
              <td>{{ nombreParametro(r.parametro) }}</td>
              <td>{{ r.tipoVinoId ? catalogo.nombre('tipos-vino', r.tipoVinoId) : 'General' }}</td>
              <td>{{ r.minimo ?? '-' }}</td>
              <td>{{ r.maximo ?? '-' }}</td>
              <td style="white-space:nowrap">
                <button class="btn btn-secondary btn-sm" (click)="editarRango(r)">Editar</button>
                <button class="btn btn-danger btn-sm" (click)="eliminarRango(r)" style="margin-left:4px">Eliminar</button>
              </td>
            </tr>
          }
        </tbody>
      </table></div>
    </div>

    @if (formAbierto()) {
      <app-ficha-modal (cerrar)="formAbierto.set(false)">
        <h3>{{ editId ? 'Editar análisis' : 'Nuevo análisis' }}{{ form.tareaId ? ' (tarea #' + form.tareaId + ')' : '' }}</h3>
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-row">
            <div class="form-group">
              <label for="analisis-barricaId">Recipiente *</label>
              <select id="analisis-barricaId" [(ngModel)]="form.barricaId" (ngModelChange)="tocar()" name="barricaId" required [disabled]="!!editId || !!form.tareaId">
                <option [ngValue]="null">-- Recipiente --</option>
                @for (r of conVino(); track r.id) { <option [ngValue]="r.id">{{ r.nombre }} · {{ nombreVino(r.vinoId) }}</option> }
              </select>
            </div>
            <div class="form-group">
              <label for="analisis-fecha">Fecha *</label>
              <input id="analisis-fecha" type="date" [(ngModel)]="form.fecha" name="fecha" required [max]="hoy">
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label for="analisis-origen">Origen *</label>
              <select id="analisis-origen" [(ngModel)]="form.origen" name="origen" required>
                <option value="INTERNO">Interno (en bodega)</option>
                <option value="LABORATORIO">Laboratorio externo</option>
              </select>
            </div>
            @if (form.origen === 'LABORATORIO') {
              <div class="form-group">
                <label for="analisis-laboratorio">Laboratorio</label>
                <input id="analisis-laboratorio" maxlength="255" [(ngModel)]="form.laboratorio" name="laboratorio">
              </div>
            }
          </div>
          <fieldset class="parametros">
            <legend>Valores medidos (al menos uno)</legend>
            <div class="rejilla">
              @for (p of parametros; track p.valor) {
                <div class="form-group">
                  <label [for]="'analisis-' + p.valor">{{ p.nombre }}@if (p.unidad) { <small> ({{ p.unidad }})</small> }</label>
                  <input [id]="'analisis-' + p.valor" type="number" step="any" min="0" [(ngModel)]="form.valores[p.valor]"
                         (ngModelChange)="tocar()" [name]="p.valor" [attr.aria-describedby]="fueraForm(p.valor) ? 'analisis-' + p.valor + '-rango' : null"
                         [class.fuera]="!!fueraForm(p.valor)">
                  @if (fueraForm(p.valor); as aviso) { <small class="aviso-rango" [id]="'analisis-' + p.valor + '-rango'">⚠ {{ aviso }}</small> }
                </div>
              }
            </div>
          </fieldset>
          <div class="form-group">
            <label for="analisis-observaciones">Observaciones</label>
            <input id="analisis-observaciones" maxlength="500" [(ngModel)]="form.observaciones" name="observaciones">
          </div>
          @if (errorForm()) { <div class="alert alert-error" role="alert">{{ errorForm() }}</div> }
          <div class="botones">
            <button type="submit" class="btn btn-primary" [disabled]="guardando()">Guardar</button>
            <button type="button" class="btn btn-secondary" (click)="formAbierto.set(false)">Cancelar</button>
          </div>
        </form>
      </app-ficha-modal>
    }

    @if (rangoAbierto()) {
      <app-ficha-modal (cerrar)="rangoAbierto.set(false)">
        <h3>{{ rangoId ? 'Editar rango' : 'Nuevo rango' }}</h3>
        <form ngNativeValidate (ngSubmit)="guardarRango()">
          <div class="form-row">
            <div class="form-group">
              <label for="rango-parametro">Parámetro *</label>
              <select id="rango-parametro" [(ngModel)]="rango.parametro" name="parametro" required>
                @for (p of parametros; track p.valor) { <option [ngValue]="p.valor">{{ p.nombre }}</option> }
              </select>
            </div>
            <div class="form-group">
              <label for="rango-tipoVinoId">Tipo de vino</label>
              <select id="rango-tipoVinoId" [(ngModel)]="rango.tipoVinoId" name="tipoVinoId">
                <option [ngValue]="null">General (todos)</option>
                @for (t of tiposVino(); track t.id) { <option [ngValue]="t.id">{{ t.nombre }}</option> }
              </select>
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label for="rango-minimo">Mínimo</label>
              <input id="rango-minimo" type="number" step="any" [(ngModel)]="rango.minimo" name="minimo">
            </div>
            <div class="form-group">
              <label for="rango-maximo">Máximo</label>
              <input id="rango-maximo" type="number" step="any" [(ngModel)]="rango.maximo" name="maximo">
            </div>
          </div>
          @if (errorRango()) { <div class="alert alert-error" role="alert">{{ errorRango() }}</div> }
          <div class="botones">
            <button type="submit" class="btn btn-primary" [disabled]="guardando()">{{ guardando() ? 'Guardando…' : 'Guardar' }}</button>
            <button type="button" class="btn btn-secondary" (click)="rangoAbierto.set(false)">Cancelar</button>
          </div>
        </form>
      </app-ficha-modal>
    }
  `,
  styles: [`
    .cabecera { display: flex; justify-content: space-between; align-items: center; gap: 8px; margin-bottom: 12px; }
    .filtro { max-width: 320px; }
    .seccion { font-size: 15px; margin: 16px 0 8px; }
    .graficas { display: grid; grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 12px; }
    .grafica { margin: 0; padding: 8px; border: 1px solid #eee; border-radius: 6px; }
    .grafica figcaption { font-size: 13px; margin-bottom: 4px; }
    .grafica svg { width: 100%; height: auto; display: block; overflow: visible; }
    .banda { fill: #e8e8e8; }
    .linea { fill: none; stroke: #6b2fa0; stroke-width: 2; stroke-linejoin: round; stroke-linecap: round; }
    circle { fill: #6b2fa0; stroke: #fff; stroke-width: 2; }
    circle.fuera { fill: #c62828; }
    .valor { display: inline-block; margin-right: 10px; white-space: nowrap; }
    .valor.fuera { color: #c62828; font-weight: 600; }
    .aviso-rango { color: #c62828; font-size: 12px; display: block; }
    input.fuera { border-color: #c62828; }
    .detalle { font-size: 12px; color: #666; }
    .ayuda { font-size: 13px; color: #666; }
    .parametros { border: 1px solid #ddd; border-radius: 6px; padding: 8px 12px; margin: 8px 0; }
    .rejilla { display: grid; grid-template-columns: repeat(auto-fill, minmax(160px, 1fr)); gap: 0 12px; }
    .botones { display: flex; gap: 8px; margin-top: 16px; }
    .paginas { display: flex; justify-content: center; gap: 8px; margin-top: 16px; align-items: center; }
  `]
})
export class AnalisisComponent implements OnInit {
  readonly parametros = PARAMETROS;
  readonly ancho = ANCHO;
  readonly alto = ALTO;
  readonly hoy = hoy();
  readonly catalogo = inject(CatalogoOpcionesService);
  readonly tiposVino = this.catalogo.opciones('tipos-vino');
  private readonly api = inject(ApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  private readonly confirmacion = inject(ConfirmacionService);

  readonly items = signal<Analisis[]>([]);
  readonly page = signal<Page<Analisis> | null>(null);
  readonly pagina = signal(0);
  readonly recipientes = signal<Recipiente[]>([]);
  readonly vinos = signal<Vino[]>([]);
  readonly rangos = signal<Rango[]>([]);
  readonly filtroBarrica = signal<number | null>(null);
  readonly errorListado = signal<string | null>(null);
  readonly conVino = computed(() => this.recipientes().filter(r => r.vinoId));

  readonly formAbierto = signal(false);
  readonly guardando = signal(false);
  readonly errorForm = signal<string | null>(null);
  editId: number | null = null;
  form = this.formVacio();
  /** Cambia al tocar el formulario para que se recalculen los avisos de rango (form es un objeto plano). */
  private readonly version = signal(0);

  readonly rangoAbierto = signal(false);
  readonly errorRango = signal<string | null>(null);
  rangoId: number | null = null;
  rango: { parametro: Parametro; tipoVinoId: number | null; minimo: number | null; maximo: number | null } =
    { parametro: 'PH', tipoVinoId: null, minimo: null, maximo: null };

  /** Una serie por parámetro con al menos dos valores, solo con un recipiente elegido (mezclar recipientes no dice nada). */
  readonly series = computed<Serie[]>(() => {
    const barrica = this.filtroBarrica();
    if (!barrica) return [];
    const analisis = [...this.items()].sort((a, b) => a.fecha.localeCompare(b.fecha) || a.id - b.id);
    return PARAMETROS.flatMap(p => {
      const datos = analisis.filter(a => a.valores[p.valor] != null);
      if (datos.length < 2) return [];
      const valores = datos.map(a => Number(a.valores[p.valor]));
      const rango = this.rangoPara(p.valor, datos[datos.length - 1].vinoId);
      const limites = [...valores, rango?.minimo, rango?.maximo].filter((v): v is number => v != null);
      let min = Math.min(...limites);
      let max = Math.max(...limites);
      if (min === max) { min -= 1; max += 1; }
      const y = (v: number) => MARGEN + (ALTO - 2 * MARGEN) * (1 - (v - min) / (max - min));
      const x = (i: number) => MARGEN + (ANCHO - 2 * MARGEN) * i / (datos.length - 1);
      const puntos = datos.map((a, i) => ({
        x: x(i), y: y(valores[i]), valor: valores[i], fecha: a.fecha,
        fuera: a.fueraDeRango.some(f => f.parametro === p.valor),
      }));
      const banda = rango ? (() => {
        const arriba = y(rango.maximo ?? max);
        return { y: arriba, alto: y(rango.minimo ?? min) - arriba };
      })() : null;
      return [{
        parametro: p.valor, nombre: p.nombre, unidad: p.unidad, ultimo: valores[valores.length - 1], puntos, banda,
        linea: puntos.map(pt => `${pt.x},${pt.y}`).join(' '),
      }];
    });
  });

  ngOnInit() {
    const q = this.route.snapshot.queryParamMap;
    const barrica = Number(q.get('barricaId')) || null;
    this.filtroBarrica.set(barrica);
    this.api.getPage<Recipiente>('barricas', 0, 500).subscribe(p => this.recipientes.set(p.content));
    this.api.getPage<Vino>('vinos', 0, 500).subscribe(p => this.vinos.set(p.content));
    this.api.get<Rango[]>('analisis/rangos').subscribe(r => this.rangos.set(r));
    this.cargar(0);
    if (q.get('nueva') && this.auth.esAdmin()) {
      this.nuevo(barrica, Number(q.get('tareaId')) || null);
      this.router.navigate([], { queryParams: { nueva: null, tareaId: null }, queryParamsHandling: 'merge', replaceUrl: true });
    }
  }

  cargar(pagina: number) {
    // Con un recipiente elegido se traen más para que la gráfica enseñe la evolución completa.
    const tamano = this.filtroBarrica() ? 100 : 20;
    this.api.getPage<Analisis>('analisis', pagina, tamano, { barricaId: this.filtroBarrica() }).subscribe(p => {
      this.page.set(p); this.items.set(p.content); this.pagina.set(p.number);
    });
  }

  filtrar(barrica: number | null) {
    this.filtroBarrica.set(barrica);
    this.router.navigate([], { queryParams: { barricaId: barrica }, queryParamsHandling: 'merge', replaceUrl: true });
    this.cargar(0);
  }

  tocar() { this.version.update(v => v + 1); }

  nombreRecipiente(id: number): string { return this.recipientes().find(r => r.id === id)?.nombre ?? `#${id}`; }
  nombreVino(id: number | null): string { return id == null ? '-' : this.vinos().find(v => v.id === id)?.nombre ?? `#${id}`; }
  nombreParametro(p: Parametro): string { return PARAMETROS.find(x => x.valor === p)?.nombre ?? p; }

  valoresDe(a: Analisis) {
    return PARAMETROS.filter(p => a.valores[p.valor] != null).map(p => ({
      parametro: p.valor, corto: p.corto, valor: a.valores[p.valor],
      fuera: a.fueraDeRango.some(f => f.parametro === p.valor),
    }));
  }

  textoFuera(a: Analisis): string {
    return a.fueraDeRango.map(f => `${this.nombreParametro(f.parametro)} ${f.valor} (${this.textoRango(f.minimo, f.maximo)})`).join(', ');
  }

  /** El rango que aplica: el del tipo del vino si lo hay; si no, el general. Igual que el backend. */
  rangoPara(parametro: Parametro, vinoId: number | null): Rango | null {
    const tipo = this.vinos().find(v => v.id === vinoId)?.tipoVinoId ?? null;
    const delParametro = this.rangos().filter(r => r.parametro === parametro);
    return delParametro.find(r => tipo != null && r.tipoVinoId === tipo) ?? delParametro.find(r => r.tipoVinoId == null) ?? null;
  }

  /** Aviso al escribir un valor fuera del rango del vino del recipiente elegido, o null. */
  fueraForm(parametro: Parametro): string | null {
    this.version();
    const valor = this.form.valores[parametro];
    if (valor == null || (valor as unknown) === '') return null;
    const vino = this.recipientes().find(r => r.id === this.form.barricaId)?.vinoId ?? null;
    const rango = this.rangoPara(parametro, vino);
    if (!rango) return null;
    const fuera = (rango.minimo != null && valor < rango.minimo) || (rango.maximo != null && valor > rango.maximo);
    return fuera ? `Fuera de rango (${this.textoRango(rango.minimo, rango.maximo)})` : null;
  }

  nuevo(barricaId: number | null = this.filtroBarrica(), tareaId: number | null = null) {
    this.editId = null;
    this.form = { ...this.formVacio(), barricaId, tareaId };
    this.errorForm.set(null);
    this.tocar();
    this.formAbierto.set(true);
  }

  editar(a: Analisis) {
    this.editId = a.id;
    this.form = {
      barricaId: a.barricaId, fecha: a.fecha, origen: a.origen, laboratorio: a.laboratorio,
      observaciones: a.observaciones, tareaId: null, valores: { ...a.valores },
    };
    this.errorForm.set(null);
    this.tocar();
    this.formAbierto.set(true);
  }

  guardar() {
    const valores = Object.fromEntries(Object.entries(this.form.valores)
      .filter(([, v]) => v != null && (v as unknown) !== ''));
    if (!Object.keys(valores).length) {
      this.errorForm.set('Escribe al menos un valor medido.');
      return;
    }
    const cuerpo = {
      barricaId: this.form.barricaId, fecha: this.form.fecha, origen: this.form.origen,
      laboratorio: this.form.origen === 'LABORATORIO' ? this.form.laboratorio : null,
      tareaId: this.form.tareaId, observaciones: this.form.observaciones || null, valores,
    };
    this.guardando.set(true);
    const peticion = this.editId ? this.api.put<Analisis>(`analisis/${this.editId}`, cuerpo)
      : this.api.post<Analisis>('analisis', cuerpo);
    peticion.subscribe({
      next: a => {
        this.guardando.set(false);
        this.formAbierto.set(false);
        this.cargar(this.pagina());
        if (a.fueraDeRango.length) this.confirmacion.avisar(`Análisis guardado con valores fuera de rango: ${this.textoFuera(a)}.`);
      },
      error: err => { this.guardando.set(false); this.errorForm.set(mensajeError(err, 'No se pudo guardar el análisis')); },
    });
  }

  async eliminar(a: Analisis) {
    const mensaje = `¿Eliminar el análisis del ${a.fecha} de ${this.nombreRecipiente(a.barricaId)}? No se puede deshacer.`;
    if (!(await this.confirmacion.pedir(mensaje, { aceptar: 'Eliminar', peligro: true }))) return;
    this.api.delete(`analisis/${a.id}`).subscribe({
      next: () => { this.errorListado.set(null); this.cargar(this.pagina()); },
      error: err => this.errorListado.set(mensajeError(err, 'No se pudo eliminar')),
    });
  }

  nuevoRango() {
    this.rangoId = null;
    this.rango = { parametro: 'PH', tipoVinoId: null, minimo: null, maximo: null };
    this.errorRango.set(null);
    this.rangoAbierto.set(true);
  }

  editarRango(r: Rango) {
    this.rangoId = r.id;
    this.rango = { parametro: r.parametro, tipoVinoId: r.tipoVinoId, minimo: r.minimo, maximo: r.maximo };
    this.errorRango.set(null);
    this.rangoAbierto.set(true);
  }

  guardarRango() {
    this.guardando.set(true);
    const peticion = this.rangoId ? this.api.put<Rango>(`analisis/rangos/${this.rangoId}`, this.rango)
      : this.api.post<Rango>('analisis/rangos', this.rango);
    peticion.subscribe({
      next: () => {
        this.guardando.set(false);
        this.rangoAbierto.set(false);
        this.api.get<Rango[]>('analisis/rangos').subscribe(r => this.rangos.set(r));
        this.cargar(this.pagina());
      },
      error: err => { this.guardando.set(false); this.errorRango.set(mensajeError(err, 'No se pudo guardar el rango')); },
    });
  }

  async eliminarRango(r: Rango) {
    if (!(await this.confirmacion.pedir(`¿Eliminar el rango de ${this.nombreParametro(r.parametro)}?`, { aceptar: 'Eliminar', peligro: true }))) return;
    this.api.delete(`analisis/rangos/${r.id}`).subscribe(() => {
      this.rangos.update(lista => lista.filter(x => x.id !== r.id));
      this.cargar(this.pagina());
    });
  }

  private textoRango(minimo: number | null, maximo: number | null): string {
    if (minimo != null && maximo != null) return `${minimo}–${maximo}`;
    return minimo != null ? `mín. ${minimo}` : `máx. ${maximo}`;
  }

  private formVacio() {
    return {
      barricaId: null as number | null, fecha: hoy(), origen: 'INTERNO' as 'INTERNO' | 'LABORATORIO',
      laboratorio: null as string | null, observaciones: null as string | null, tareaId: null as number | null,
      valores: {} as Partial<Record<Parametro, number>>,
    };
  }
}
