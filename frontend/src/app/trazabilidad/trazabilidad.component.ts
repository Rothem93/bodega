import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService, mensajeError } from '../shared/api.service';

export type TipoTraza = 'barrica' | 'vino' | 'botella';
type TipoEvento = 'ALTA' | 'LLENADO' | 'VACIADO' | 'LIMPIEZA' | 'AJUSTE' | 'TRASIEGO' | 'RELLENO' | 'MERMA'
  | 'COUPAGE' | 'TRATAMIENTO' | 'ANALISIS' | 'EMBOTELLADO';

export interface Evento {
  fecha: string | null; tipo: TipoEvento; barricaId: number | null; barrica: string | null;
  vinoId: number | null; vino: string | null; descripcion: string; usuario: string | null;
  referencia: string | null; alerta: boolean;
}
interface Componente { vinoId: number; vino: string; litros: number; porcentaje: number; }
interface Lote { id: number; codigo: string; anoCosecha: number; vinedo: string | null; variedad: string | null; }
export interface FichaBotella {
  botellaId: number; codigoBarras: string | null; fechaEmbotellado: string | null; cantidad: number;
  vinoId: number | null; vino: string | null; lote: Lote | null; barricaId: number | null; barrica: string | null;
  composicion: Componente[]; recipientes: string[]; eventos: Evento[];
}
interface Opcion { id: number; texto: string; }

const NOMBRES_EVENTO: Record<TipoEvento, string> = {
  ALTA: 'Alta', LLENADO: 'Llenado', VACIADO: 'Vaciado', LIMPIEZA: 'Limpieza', AJUSTE: 'Ajuste',
  TRASIEGO: 'Trasiego', RELLENO: 'Relleno', MERMA: 'Merma', COUPAGE: 'Coupage', TRATAMIENTO: 'Tratamiento',
  ANALISIS: 'Análisis', EMBOTELLADO: 'Embotellado',
};
const TIPOS: { valor: TipoTraza; nombre: string }[] = [
  { valor: 'botella', nombre: 'Botella' }, { valor: 'vino', nombre: 'Vino' }, { valor: 'barrica', nombre: 'Recipiente' },
];

@Component({
  selector: 'app-trazabilidad',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="card">
      <h2>Trazabilidad</h2>
      <p class="ayuda">Historia de una botella, un vino o un recipiente: llenados, trasiegos, coupages, tratamientos, análisis y embotellados.</p>
      <div class="form-row" style="grid-template-columns: 1fr 2fr">
        <div class="form-group"><label for="traza-tipo">Qué</label>
          <select id="traza-tipo" [ngModel]="tipo()" (ngModelChange)="elegirTipo($event)">
            @for (t of tipos; track t.valor) { <option [ngValue]="t.valor">{{ t.nombre }}</option> }
          </select>
        </div>
        <div class="form-group"><label for="traza-id">{{ nombreTipo() }}</label>
          <select id="traza-id" [ngModel]="id()" (ngModelChange)="elegir($event)">
            <option [ngValue]="null">-- Seleccione --</option>
            @for (o of opciones(); track o.id) { <option [ngValue]="o.id">{{ o.texto }}</option> }
          </select>
        </div>
      </div>
      @if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }
    </div>

    @if (ficha(); as f) {
      <div class="card">
        <h3>Botella #{{ f.botellaId }}@if (f.codigoBarras) { · <code>{{ f.codigoBarras }}</code> }</h3>
        <dl class="ficha">
          <dt>Vino</dt>
          <dd>@if (f.vinoId) { <a routerLink="/trazabilidad" [queryParams]="{ vinoId: f.vinoId }">{{ f.vino }}</a> } @else { - }</dd>
          <dt>Embotellado</dt><dd>{{ f.fechaEmbotellado ? (f.fechaEmbotellado | date:'dd/MM/yyyy HH:mm') : '-' }} · {{ f.cantidad }} botellas</dd>
          <dt>Del recipiente</dt>
          <dd>@if (f.barricaId) { <a routerLink="/trazabilidad" [queryParams]="{ barricaId: f.barricaId }">{{ f.barrica }}</a> } @else { Sin registrar (anterior al registro o alta a mano) }</dd>
          <dt>Lote</dt>
          <dd>@if (f.lote) { {{ f.lote.codigo }} · cosecha {{ f.lote.anoCosecha }}{{ f.lote.vinedo ? ' · ' + f.lote.vinedo : '' }}{{ f.lote.variedad ? ' · ' + f.lote.variedad : '' }} } @else { - }</dd>
          @if (f.composicion.length) {
            <dt>Composición</dt>
            <dd>
              <ul class="lista">
                @for (c of f.composicion; track c.vinoId) {
                  <li><a routerLink="/trazabilidad" [queryParams]="{ vinoId: c.vinoId }">{{ c.vino }}</a> · {{ c.litros }} L · {{ c.porcentaje }} %</li>
                }
              </ul>
            </dd>
          }
          <dt>Pasó por</dt><dd>{{ f.recipientes.length ? f.recipientes.join(' → ') : '-' }}</dd>
          <dt>Tratamientos</dt><dd>{{ tratamientos() }}</dd>
        </dl>
      </div>
    }

    @if (cargado()) {
      <div class="card">
        <h3>Historial</h3>
        @if (eventos().length) {
          <div class="chips" role="group" aria-label="Filtrar por tipo">
            <button type="button" class="chip" [class.active]="filtro() === null" [attr.aria-pressed]="filtro() === null" (click)="filtro.set(null)">Todo ({{ eventos().length }})</button>
            @for (t of tiposPresentes(); track t) {
              <button type="button" class="chip" [class.active]="filtro() === t" [attr.aria-pressed]="filtro() === t" (click)="filtro.set(t)">{{ nombreEvento(t) }}</button>
            }
          </div>
          <ol class="linea">
            @for (e of eventosFiltrados(); track $index) {
              <li [class.alerta]="e.alerta">
                <div class="cuando">
                  @if (e.fecha) { <time [attr.datetime]="e.fecha">{{ e.fecha | date:'dd/MM/yyyy HH:mm' }}</time> } @else { <span>Sin fecha</span> }
                </div>
                <div class="que">
                  <span class="badge evento evento-{{ e.tipo }}">{{ nombreEvento(e.tipo) }}</span>
                  @if (e.alerta) { <span class="aviso" role="img" aria-label="Fuera de rango">⚠</span> }
                  {{ e.descripcion }}
                  <div class="meta">
                    @if (e.barrica && tipo() !== 'barrica') { <a routerLink="/trazabilidad" [queryParams]="{ barricaId: e.barricaId }">{{ e.barrica }}</a> · }
                    @if (e.vino && tipo() !== 'vino') { <a routerLink="/trazabilidad" [queryParams]="{ vinoId: e.vinoId }">{{ e.vino }}</a> · }
                    {{ e.referencia }}@if (e.usuario) { · {{ e.usuario }} }
                  </div>
                </div>
              </li>
            }
          </ol>
        } @else {
          <p class="ayuda">Sin historial registrado.</p>
        }
      </div>
    }
  `,
  styles: [`
    .ayuda { color: #666; font-size: 14px; }
    .ficha { display: grid; grid-template-columns: max-content 1fr; gap: 6px 16px; margin: 0; }
    .ficha dt { font-weight: 600; color: #555; }
    .ficha dd { margin: 0; }
    .lista { margin: 0; padding-left: 18px; }
    .linea { list-style: none; margin: 12px 0 0; padding: 0; border-left: 2px solid #e0e0e0; }
    .linea li { position: relative; padding: 6px 0 10px 16px; display: grid; grid-template-columns: 130px 1fr; gap: 8px; }
    .linea li::before { content: ''; position: absolute; left: -6px; top: 12px; width: 10px; height: 10px; border-radius: 50%; background: #6b2fa0; }
    .linea li.alerta::before { background: #c62828; }
    .cuando { color: #666; font-size: 13px; padding-top: 2px; }
    .meta { color: #777; font-size: 12px; margin-top: 2px; }
    .aviso { color: #c62828; }
    .evento { background: #f3e5f5; color: #6b2fa0; margin-right: 4px; }
    .evento-ANALISIS { background: #e3f2fd; color: #1565c0; }
    .evento-TRATAMIENTO { background: #e0f2f1; color: #00695c; }
    .evento-MERMA, .evento-VACIADO { background: #fff3e0; color: #e65100; }
    .evento-EMBOTELLADO { background: #e8f5e9; color: #2e7d32; }
    @media (max-width: 600px) {
      .linea li { grid-template-columns: 1fr; gap: 2px; }
      .ficha { grid-template-columns: 1fr; }
      .ficha dt { margin-top: 6px; }
    }
  `]
})
export class TrazabilidadComponent implements OnInit {
  readonly tipos = TIPOS;
  readonly tipo = signal<TipoTraza>('botella');
  readonly id = signal<number | null>(null);
  readonly opciones = signal<Opcion[]>([]);
  readonly eventos = signal<Evento[]>([]);
  readonly ficha = signal<FichaBotella | null>(null);
  readonly cargado = signal(false);
  readonly error = signal<string | null>(null);
  readonly filtro = signal<TipoEvento | null>(null);

  readonly nombreTipo = computed(() => TIPOS.find(t => t.valor === this.tipo())!.nombre);
  readonly tiposPresentes = computed(() => [...new Set(this.eventos().map(e => e.tipo))]);
  readonly eventosFiltrados = computed(() => {
    const f = this.filtro();
    return f ? this.eventos().filter(e => e.tipo === f) : this.eventos();
  });
  readonly tratamientos = computed(() => {
    const n = this.eventos().filter(e => e.tipo === 'TRATAMIENTO').length;
    return n === 0 ? 'Ninguno registrado' : `${n} (ver historial)`;
  });

  private readonly api = inject(ApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  ngOnInit() {
    // ?botellaId= | ?vinoId= | ?barricaId=: los enlaces de fichas, escáner y la propia línea de tiempo.
    this.route.queryParamMap.subscribe(p => {
      const desdeUrl = TIPOS.map(t => ({ tipo: t.valor, id: Number(p.get(`${t.valor}Id`)) })).find(x => x.id > 0);
      if (desdeUrl) {
        const cambiaTipo = desdeUrl.tipo !== this.tipo() || !this.opciones().length;
        this.tipo.set(desdeUrl.tipo);
        if (cambiaTipo) this.cargarOpciones();
        this.id.set(desdeUrl.id);
        this.cargar();
      } else if (!this.opciones().length) {
        this.cargarOpciones();
      }
    });
  }

  nombreEvento(t: TipoEvento): string { return NOMBRES_EVENTO[t] ?? t; }

  elegirTipo(t: TipoTraza) {
    this.tipo.set(t);
    this.id.set(null);
    this.limpiar();
    this.cargarOpciones();
    this.router.navigate([], { queryParams: {}, replaceUrl: true });
  }

  elegir(id: number | null) {
    if (id === null) { this.id.set(null); this.limpiar(); return; }
    this.router.navigate([], { queryParams: { [`${this.tipo()}Id`]: id } });
  }

  private limpiar() {
    this.eventos.set([]);
    this.ficha.set(null);
    this.cargado.set(false);
    this.filtro.set(null);
    this.error.set(null);
  }

  private cargar() {
    const id = this.id();
    if (id === null) return;
    this.limpiar();
    if (this.tipo() === 'botella') {
      this.api.get<FichaBotella>(`trazabilidad/botella/${id}`).subscribe({
        next: f => { this.ficha.set(f); this.eventos.set(f.eventos); this.cargado.set(true); },
        error: err => this.error.set(mensajeError(err, 'No se pudo cargar la trazabilidad')),
      });
    } else {
      this.api.get<Evento[]>(`trazabilidad/${this.tipo()}/${id}`).subscribe({
        next: e => { this.eventos.set(e); this.cargado.set(true); },
        error: err => this.error.set(mensajeError(err, 'No se pudo cargar la trazabilidad')),
      });
    }
  }

  private cargarOpciones() {
    const tipo = this.tipo();
    if (tipo === 'barrica') {
      this.api.getPage<{ id: number; nombre: string }>('barricas', 0, 1000)
        .subscribe(p => this.opciones.set(p.content.map(b => ({ id: b.id, texto: b.nombre }))));
    } else if (tipo === 'vino') {
      this.api.getPage<{ id: number; nombre: string }>('vinos', 0, 1000)
        .subscribe(p => this.opciones.set(p.content.map(v => ({ id: v.id, texto: v.nombre }))));
    } else {
      // Las botellas se muestran con su vino y fecha: se piden también los vinos para el nombre.
      this.api.getPage<{ id: number; nombre: string }>('vinos', 0, 1000).subscribe(vinos => {
        const nombre = new Map(vinos.content.map(v => [v.id, v.nombre]));
        this.api.getPage<{ id: number; vinoId: number | null; fechaEmbotellado: string | null; codigoBarras: string | null; cantidad: number }>('botellas', 0, 1000)
          .subscribe(p => this.opciones.set(p.content.map(b => ({
            id: b.id,
            texto: `#${b.id} · ${b.vinoId ? nombre.get(b.vinoId) ?? 'vino #' + b.vinoId : 'sin vino'}`
              + `${b.fechaEmbotellado ? ' · ' + new Date(b.fechaEmbotellado).toLocaleDateString() : ''}`
              + `${b.codigoBarras ? ' · ' + b.codigoBarras : ''}`,
          }))));
      });
    }
  }
}
