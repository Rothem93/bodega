import { Component, ElementRef, Injector, afterNextRender, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ApiService, mensajeError } from '../shared/api.service';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';
import { NOMBRE_POR_TIPO } from '../shared/rutas';

/** Ficha de cualquier listado con código: lo justo para elegir qué imprimir. */
interface Ficha {
  id: number;
  codigoBarras: string | null;
  nombre?: string;
  codigo?: string;
}

export interface EtiquetaCodigo { tipo: string; id: number; codigo: string; nombre: string; detalle: string | null; }

/** Tipos con código: ruta de su API, el {@code TipoCodigo} del backend y cómo se llama cada ficha en la lista. */
export const TIPOS_CODIGO: Record<string, { api: string; tipo: string; nombre: (f: Ficha) => string }> = {
  barrica: { api: 'barricas', tipo: 'BARRICA', nombre: f => f.nombre ?? '' },
  botella: { api: 'botellas', tipo: 'BOTELLA', nombre: f => `Botella #${f.id}` },
  vino: { api: 'vinos', tipo: 'VINO', nombre: f => f.nombre ?? '' },
  lote: { api: 'lotes', tipo: 'LOTE', nombre: f => f.codigo ?? '' },
  corcho: { api: 'corchos', tipo: 'CORCHO', nombre: f => f.nombre ?? '' },
  canula: { api: 'canulas', tipo: 'CANULA', nombre: f => f.nombre ?? '' },
  etiqueta: { api: 'etiquetas', tipo: 'ETIQUETA', nombre: f => f.nombre ?? '' },
  producto_enologico: { api: 'productos-enologicos', tipo: 'PRODUCTO_ENOLOGICO', nombre: f => f.nombre ?? '' },
  material_auxiliar: { api: 'materiales-auxiliares', tipo: 'MATERIAL_AUXILIAR', nombre: f => f.nombre ?? '' },
};

/** Hojas A4 de pegatinas habituales (sin márgenes: imprimir al 100 %). */
export const FORMATOS = {
  '3x8': { texto: '70 × 37 mm · 24 por hoja A4 (3 × 8)', columnas: 3, filas: 8, ancho: 70, alto: 37 },
  '4x10': { texto: '52,5 × 29,7 mm · 40 por hoja A4 (4 × 10)', columnas: 4, filas: 10, ancho: 52.5, alto: 29.7 },
  '2x7': { texto: '105 × 42,4 mm · 14 por hoja A4 (2 × 7)', columnas: 2, filas: 7, ancho: 105, alto: 42.4 },
} as const;
export type Formato = keyof typeof FORMATOS;

/** Reparte las pegatinas (con sus copias) en hojas de {@code porHoja}. */
export function enHojas<T>(etiquetas: T[], copias: number, porHoja: number): T[][] {
  const todas = etiquetas.flatMap(e => Array.from({ length: copias }, () => e));
  const hojas: T[][] = [];
  for (let i = 0; i < todas.length; i += porHoja) hojas.push(todas.slice(i, i + porHoja));
  return hojas;
}

/**
 * Impresión de pegatinas con código de barras (Code 128, lo leen el escáner de la app y los lectores de mano).
 * Se elige el tipo y las fichas; las que no tienen código reciben uno generado al preparar las etiquetas.
 * Enlaces: {@code /codigos?tipo=corcho} y {@code /codigos?tipo=barrica&ids=1,2}.
 */
@Component({
  selector: 'app-codigos',
  standalone: true,
  imports: [CampoValidadoDirective, FormsModule],
  template: `
    <div class="card no-imprimir">
      <h2>Imprimir códigos de barras</h2>
      <p class="ayuda">Elige las fichas y el tamaño de la hoja de pegatinas. Las que no tienen código reciben uno al preparar las etiquetas.</p>

      <div class="form-row">
        <div class="form-group">
          <label for="codigos-tipo">Qué imprimir</label>
          <select id="codigos-tipo" [ngModel]="tipo()" (ngModelChange)="elegirTipo($event)">
            @for (t of tipos; track t) { <option [value]="t">{{ nombreTipo(t) }}</option> }
          </select>
        </div>
        <div class="form-group">
          <label for="codigos-formato">Hoja de pegatinas</label>
          <select id="codigos-formato" [ngModel]="formato()" (ngModelChange)="formato.set($event)">
            @for (f of formatos; track f) { <option [value]="f">{{ textoFormato(f) }}</option> }
          </select>
        </div>
      </div>

      @if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }

      <div class="table-responsive"><table>
        <thead><tr>
          <th style="width:1%">
            <input type="checkbox" aria-label="Seleccionar todas" [checked]="todasElegidas()"
                   [indeterminate]="elegidas().size > 0 && !todasElegidas()" (change)="elegirTodas($any($event.target).checked)">
          </th>
          <th>Nombre</th><th>Código</th>
        </tr></thead>
        <tbody>
          @for (f of fichas(); track f.id) {
            <tr>
              <td><input type="checkbox" [attr.aria-label]="'Imprimir ' + nombreFicha(f)" [checked]="elegidas().has(f.id)" (change)="alternar(f.id)"></td>
              <td>{{ nombreFicha(f) }}</td>
              <td>@if (f.codigoBarras) { <code>{{ f.codigoBarras }}</code> } @else { <span class="sin-codigo">Sin código: se generará</span> }</td>
            </tr>
          } @empty {
            <tr><td colspan="3" class="sin-codigo">{{ cargando() ? 'Cargando…' : 'No hay fichas de este tipo.' }}</td></tr>
          }
        </tbody>
      </table></div>

      <div class="acciones-codigos">
        <div class="form-group copias">
          <label for="codigos-copias">Copias de cada una</label>
          <input id="codigos-copias" type="number" min="1" max="100" [(ngModel)]="copias" name="copias">
        </div>
        <button type="button" class="btn btn-primary" [disabled]="!elegidas().size || preparando()" (click)="preparar()">
          {{ preparando() ? 'Preparando…' : 'Preparar ' + elegidas().size + ' etiqueta(s)' }}
        </button>
        @if (hojas().length) {
          <button type="button" class="btn btn-success" (click)="imprimir()">Imprimir</button>
          <span class="ayuda">{{ hojas().length }} hoja(s). Imprime al 100 %, sin ajustar a la página ni márgenes.</span>
        }
      </div>
    </div>

    @if (hojas().length) {
      <div class="hojas-etiquetas" [style.--ancho.mm]="medidas().ancho" [style.--alto.mm]="medidas().alto"
           [style.--columnas]="medidas().columnas" aria-label="Vista previa de las pegatinas">
        @for (hoja of hojas(); track $index) {
          <div class="hoja">
            @for (e of hoja; track $index) {
              <div class="pegatina">
                <span class="pegatina-nombre">{{ e.nombre }}</span>
                @if (e.detalle) { <span class="pegatina-detalle">{{ e.detalle }}</span> }
                <svg class="codigo" [attr.data-codigo]="e.codigo" role="img" [attr.aria-label]="'Código ' + e.codigo"></svg>
              </div>
            }
          </div>
        }
      </div>
    }
  `,
  styles: [`
    .ayuda { color: #666; font-size: 13px; margin: 6px 0 14px; }
    .sin-codigo { color: #888; font-style: italic; }
    .acciones-codigos { display: flex; align-items: flex-end; gap: 12px; flex-wrap: wrap; margin-top: 16px; }
    .acciones-codigos .form-group { margin: 0; }
    .copias input { width: 90px; }

    /* Vista previa a escala real; en pantalla, cada hoja como un papel. */
    /* margin-inline: auto centra sin recortar la izquierda cuando la hoja es más ancha que la pantalla. */
    .hojas-etiquetas { display: flex; flex-direction: column; align-items: flex-start; gap: 16px; overflow-x: auto; padding-bottom: 16px; }
    .hoja {
      width: 210mm; flex: none; margin-inline: auto; min-height: 297mm; background: white; box-shadow: 0 2px 8px rgba(0,0,0,.15);
      display: grid; grid-template-columns: repeat(var(--columnas), var(--ancho)); grid-auto-rows: var(--alto);
      justify-content: center; align-content: start;
    }
    .pegatina {
      display: flex; flex-direction: column; align-items: center; justify-content: center;
      padding: 2mm 3mm; overflow: hidden; text-align: center; outline: 1px dashed #ddd; outline-offset: -1px;
    }
    .pegatina-nombre { font-weight: 700; font-size: 10pt; line-height: 1.15; max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .pegatina-detalle { font-size: 8pt; color: #444; max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .codigo { flex: 1 1 auto; min-height: 0; width: 100%; margin-top: 1mm; }

    @media print {
      .hojas-etiquetas { display: block; padding: 0; gap: 0; overflow: visible; }
      .hoja { box-shadow: none; min-height: 0; height: 297mm; break-after: page; }
      .hoja:last-child { break-after: auto; }
      .pegatina { outline: none; }
    }
  `]
})
export class CodigosComponent {
  private readonly api = inject(ApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly injector = inject(Injector);
  private readonly host = inject(ElementRef<HTMLElement>);

  readonly tipos = Object.keys(TIPOS_CODIGO);
  readonly formatos = Object.keys(FORMATOS) as Formato[];

  readonly tipo = signal('barrica');
  readonly formato = signal<Formato>('3x8');
  readonly fichas = signal<Ficha[]>([]);
  readonly elegidas = signal<Set<number>>(new Set());
  readonly etiquetas = signal<EtiquetaCodigo[]>([]);
  readonly cargando = signal(false);
  readonly preparando = signal(false);
  readonly error = signal<string | null>(null);
  copias = 1;

  readonly medidas = computed(() => FORMATOS[this.formato()]);
  readonly hojas = computed(() => {
    const f = this.medidas();
    return enHojas(this.etiquetas(), this.copiasValidas(), f.columnas * f.filas);
  });
  readonly todasElegidas = computed(() => this.fichas().length > 0 && this.elegidas().size === this.fichas().length);

  constructor() {
    const params = this.route.snapshot.queryParamMap;
    const tipo = params.get('tipo');
    const ids = (params.get('ids') ?? '').split(',').map(Number).filter(Boolean);
    this.cargar(tipo && TIPOS_CODIGO[tipo] ? tipo : 'barrica', ids);
  }

  nombreTipo(tipo: string) { return NOMBRE_POR_TIPO[tipo] ?? tipo; }
  textoFormato(f: Formato) { return FORMATOS[f].texto; }
  nombreFicha(f: Ficha) { return TIPOS_CODIGO[this.tipo()].nombre(f); }

  elegirTipo(tipo: string) {
    this.router.navigate([], { queryParams: { tipo, ids: null }, queryParamsHandling: 'merge', replaceUrl: true });
    this.cargar(tipo, []);
  }

  /** Carga las fichas del tipo; {@code ids} llega desde otra pantalla con las que hay que dejar marcadas. */
  cargar(tipo: string, ids: number[]) {
    this.tipo.set(tipo);
    this.fichas.set([]);
    this.etiquetas.set([]);
    this.error.set(null);
    this.cargando.set(true);
    this.api.getPage<Ficha>(TIPOS_CODIGO[tipo].api, 0, 500).subscribe({
      next: p => {
        this.fichas.set(p.content);
        this.elegidas.set(new Set(ids.filter(id => p.content.some(f => f.id === id))));
        this.cargando.set(false);
      },
      error: err => { this.error.set(mensajeError(err, 'No se pudieron cargar las fichas')); this.cargando.set(false); },
    });
  }

  alternar(id: number) {
    const s = new Set(this.elegidas());
    if (s.has(id)) s.delete(id); else s.add(id);
    this.elegidas.set(s);
  }

  elegirTodas(si: boolean) {
    this.elegidas.set(si ? new Set(this.fichas().map(f => f.id)) : new Set());
  }

  /** Pide los datos de las pegatinas (el backend asigna los códigos que falten) y pinta los códigos de barras. */
  preparar() {
    const ids = this.fichas().map(f => f.id).filter(id => this.elegidas().has(id));
    this.preparando.set(true);
    this.error.set(null);
    this.api.post<EtiquetaCodigo[]>('escaneo/etiquetas', { tipo: TIPOS_CODIGO[this.tipo()].tipo, ids }).subscribe({
      next: etiquetas => {
        this.etiquetas.set(etiquetas);
        // Los códigos recién asignados se ven ya en la lista.
        const porId = new Map(etiquetas.map(e => [e.id, e.codigo]));
        this.fichas.update(fs => fs.map(f => porId.has(f.id) ? { ...f, codigoBarras: porId.get(f.id)! } : f));
        this.preparando.set(false);
        afterNextRender(() => this.pintarCodigos(), { injector: this.injector });
      },
      error: err => { this.error.set(mensajeError(err, 'No se pudieron preparar las etiquetas')); this.preparando.set(false); },
    });
  }

  imprimir() { window.print(); }

  private copiasValidas() { return Math.min(100, Math.max(1, Math.trunc(Number(this.copias) || 1))); }

  /** JsBarcode dibuja en cada {@code <svg>}; con viewBox para que se adapte al tamaño de la pegatina. */
  private async pintarCodigos() {
    const { default: JsBarcode } = await import('jsbarcode');
    this.host.nativeElement.querySelectorAll('svg.codigo').forEach((svg: Element) => {
      JsBarcode(svg, svg.getAttribute('data-codigo') ?? '', {
        format: 'CODE128', margin: 0, height: 40, width: 2, fontSize: 14, textMargin: 1,
        font: 'monospace', displayValue: true,
      });
      const ancho = svg.getAttribute('width'), alto = svg.getAttribute('height');
      if (ancho && alto) {
        svg.setAttribute('viewBox', `0 0 ${parseFloat(ancho)} ${parseFloat(alto)}`);
        svg.setAttribute('preserveAspectRatio', 'xMidYMid meet');
        svg.removeAttribute('width');
        svg.removeAttribute('height');
      }
    });
  }
}
