import { Component, OnInit, signal, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { FichaModalComponent } from '../shared/ficha-modal.component';
import { ConfirmacionService } from '../shared/confirmacion.service';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

type Estado = 'PENDIENTE' | 'EN_PROCESO' | 'COMPLETADA' | 'ERROR' | 'CANCELADA';
type Tipo = 'VACIADO' | 'LLENADO' | 'QUIMICOS_CONTROLES' | 'LIMPIADO' | 'EMBOTELLADO' | 'TRASIEGO';

interface Tarea {
  id: number; tipo: Tipo; estado: Estado; fechaProgramada: string; fechaEjecucion: string | null;
  barricaId: number | null; vinoId: number | null; litros: number | null;
  cantidadBotellas: number | null; litrosPorBotella: number | null;
  observaciones: string | null; errorDetalle: string | null; barricaDestinoId: number | null;
}
interface Barrica { id: number; nombre: string; capacidad: number; cantidad: number; vinoId: number | null; }
interface Vino { id: number; nombre: string; }
interface TareaForm {
  tipo: Tipo; fechaProgramada: string; barricaId: number | null; vinoId: number | null;
  litros: number | null; observaciones: string | null; barricaDestinoId: number | null;
}

const ESTADOS: Estado[] = ['PENDIENTE', 'EN_PROCESO', 'COMPLETADA', 'ERROR', 'CANCELADA'];
const TIPOS: { valor: Tipo; nombre: string }[] = [
  { valor: 'LLENADO', nombre: 'Llenado' },
  { valor: 'TRASIEGO', nombre: 'Trasiego' },
  { valor: 'VACIADO', nombre: 'Vaciado' },
  { valor: 'LIMPIADO', nombre: 'Limpieza' },
  { valor: 'QUIMICOS_CONTROLES', nombre: 'Químicos / controles' },
  { valor: 'EMBOTELLADO', nombre: 'Embotellado' },
];

/** Fecha y hora local en el formato de un input datetime-local (yyyy-MM-ddTHH:mm). */
function ahoraLocal(): string {
  const d = new Date();
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
  return d.toISOString().slice(0, 16);
}

@Component({
  selector: 'app-tarea-list',
  standalone: true,
  imports: [CampoValidadoDirective, FichaModalComponent, FormsModule, CommonModule, RouterLink],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px; gap:8px">
        <h2>Tareas programadas</h2>
        <div style="display:flex; gap:8px">
          <button class="btn btn-secondary" (click)="load(currentPage())" title="El planificador ejecuta las pendientes cada minuto">Actualizar</button>
          <button class="btn btn-primary" (click)="openForm()">+ Programar tarea</button>
        </div>
      </div>

      <div class="chips">
        <button class="chip" [class.active]="estado === null" (click)="elegirEstado(null)">Todas</button>
        @for (e of estados; track e) {
          <button class="chip" [class.active]="estado === e" (click)="elegirEstado(e)">{{ nombreEstado(e) }}</button>
        }
      </div>
      <div class="form-row" style="grid-template-columns: repeat(3, 1fr)">
        <div class="form-group"><label for="tarea-tipo">Tipo</label>
          <select id="tarea-tipo" [(ngModel)]="tipo" (ngModelChange)="load(0)">
            <option [ngValue]="null">Todos</option>
            @for (t of tipos; track t.valor) { <option [ngValue]="t.valor">{{ t.nombre }}</option> }
          </select>
        </div>
        <div class="form-group"><label for="tarea-desde">Desde</label><input id="tarea-desde" type="date" [(ngModel)]="desde" (ngModelChange)="load(0)"></div>
        <div class="form-group"><label for="tarea-hasta">Hasta</label><input id="tarea-hasta" type="date" [(ngModel)]="hasta" (ngModelChange)="load(0)"></div>
      </div>

      @if (aviso()) { <div class="alert alert-success" role="status">{{ aviso() }}</div> }
      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }

      <div class="table-responsive"><table>
        <thead><tr><th>Programada</th><th>Tipo</th><th>Estado</th><th>Recipiente</th><th style="min-width:200px">Detalle</th><th>Ejecutada</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (t of items(); track t.id) {
            <tr>
              <td>{{ t.fechaProgramada | date:'dd/MM/yyyy HH:mm' }}</td>
              <td>{{ nombreTipo(t.tipo) }}</td>
              <td><span class="badge badge-{{ t.estado }}">{{ nombreEstado(t.estado) }}</span></td>
              <td>{{ nombreBarrica(t.barricaId) }}</td>
              <td>
                {{ detalle(t) }}
                @if (t.observaciones) { <div style="color:#888; font-size:12px">{{ t.observaciones }}</div> }
                @if (t.errorDetalle) { <div style="color:#c62828; font-size:12px; margin-top:4px">{{ t.errorDetalle }}</div> }
              </td>
              <td>{{ t.fechaEjecucion ? (t.fechaEjecucion | date:'dd/MM/yyyy HH:mm') : '-' }}</td>
              <td style="white-space:nowrap">
                @if (t.estado === 'PENDIENTE') {
                  @if (t.tipo === 'QUIMICOS_CONTROLES') {
                    <a class="btn btn-success btn-sm" routerLink="/analisis" [queryParams]="{ nueva: 1, barricaId: t.barricaId, tareaId: t.id }" style="text-decoration:none">Registrar resultado</a>
                  } @else {
                    <button class="btn btn-success btn-sm" (click)="ejecutar(t)" [disabled]="ocupada() === t.id">Ejecutar ahora</button>
                  }
                  <button class="btn btn-danger btn-sm" (click)="cancelar(t)" [disabled]="ocupada() === t.id" style="margin-left:4px">Cancelar</button>
                }
              </td>
            </tr>
          } @empty {
            <tr><td colspan="7" style="text-align:center; color:#888">No hay tareas con estos filtros.</td></tr>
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
        <h3>Programar tarea</h3>
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-row">
            <div class="form-group"><label for="tarea-tipo-2">Tipo *</label>
              <select id="tarea-tipo-2" [(ngModel)]="form.tipo" name="tipo" (ngModelChange)="cambiarTipo()">
                @for (t of tipos; track t.valor) { <option [ngValue]="t.valor">{{ t.nombre }}</option> }
              </select>
            </div>
            <div class="form-group"><label for="tarea-fechaProgramada">Fecha y hora *</label>
              <input id="tarea-fechaProgramada" type="datetime-local" [(ngModel)]="form.fechaProgramada" name="fechaProgramada" required>
            </div>
          </div>

          @if (form.tipo === 'EMBOTELLADO') {
            <!-- El embotellado necesita barrica, tamaño y materiales con stock: lo calcula el asistente. -->
            <div class="alert alert-info">
              Los embotellados se programan desde el asistente, que calcula las botellas posibles con el vino, la barrica y los materiales elegidos.
            </div>
            <a class="btn btn-primary" routerLink="/embotellar" style="text-decoration:none">Ir al asistente de embotellado</a>
          } @else {
            <div class="form-group"><label for="tarea-barricaId">Recipiente *</label>
              <select id="tarea-barricaId" [(ngModel)]="form.barricaId" name="barricaId" required>
                <option [ngValue]="null">-- Seleccione un recipiente --</option>
                @for (b of barricas(); track b.id) {
                  <option [ngValue]="b.id">{{ b.nombre }} · {{ b.cantidad }} / {{ b.capacidad }} L{{ b.vinoId ? ' · ' + nombreVino(b.vinoId) : '' }}</option>
                }
              </select>
            </div>
            @if (form.tipo === 'LLENADO') {
              <div class="form-row">
                <div class="form-group"><label for="tarea-vinoId">Vino *</label>
                  <select id="tarea-vinoId" [(ngModel)]="form.vinoId" name="vinoId" required>
                    <option [ngValue]="null">-- Seleccione un vino --</option>
                    @for (v of vinos(); track v.id) { <option [ngValue]="v.id">{{ v.nombre }}</option> }
                  </select>
                </div>
                <div class="form-group"><label for="tarea-litros">Litros</label>
                  <input id="tarea-litros" type="number" min="0.001" step="0.001" [(ngModel)]="form.litros" name="litros" placeholder="Hasta la capacidad">
                </div>
              </div>
            }
            @if (form.tipo === 'TRASIEGO') {
              <div class="form-row">
                <div class="form-group"><label for="tarea-barricaDestinoId">Destino *</label>
                  <select id="tarea-barricaDestinoId" [(ngModel)]="form.barricaDestinoId" name="barricaDestinoId" required>
                    <option [ngValue]="null">-- Seleccione un recipiente --</option>
                    @for (b of barricas(); track b.id) {
                      @if (b.id !== form.barricaId) {
                        <option [ngValue]="b.id">{{ b.nombre }} · {{ b.cantidad }} / {{ b.capacidad }} L{{ b.vinoId ? ' · ' + nombreVino(b.vinoId) : '' }}</option>
                      }
                    }
                  </select>
                </div>
                <div class="form-group"><label for="tarea-litros-trasiego">Litros</label>
                  <input id="tarea-litros-trasiego" type="number" min="0.001" step="0.001" [(ngModel)]="form.litros" name="litros" placeholder="Todo lo que tenga">
                </div>
              </div>
            }
            <div class="form-group"><label for="tarea-observaciones">Observaciones</label><textarea id="tarea-observaciones" [(ngModel)]="form.observaciones" name="observaciones" rows="2"></textarea></div>
            @if (errorForm()) { <div class="alert alert-error" role="alert">{{ errorForm() }}</div> }
            <div style="display:flex; gap:8px; margin-top:16px">
              <button type="submit" class="btn btn-primary" [disabled]="guardando() || !puedeGuardar()">Programar</button>
              <button type="button" class="btn btn-secondary" (click)="closeForm()">Cancelar</button>
            </div>
          }
        </form>
      </app-ficha-modal>
    }
  `
})
export class TareaListComponent implements OnInit {
  readonly estados = ESTADOS;
  readonly tipos = TIPOS;

  items = signal<Tarea[]>([]);
  page = signal<Page<Tarea> | null>(null);
  currentPage = signal(0);
  barricas = signal<Barrica[]>([]);
  vinos = signal<Vino[]>([]);
  errorListado = signal<string | null>(null);
  aviso = signal<string | null>(null);
  ocupada = signal<number | null>(null);

  estado: Estado | null = null;
  tipo: Tipo | null = null;
  desde: string | null = null;
  hasta: string | null = null;

  showForm = signal(false);
  guardando = signal(false);
  errorForm = signal<string | null>(null);
  form: TareaForm = this.formVacio();

  private readonly confirmacion = inject(ConfirmacionService);
  constructor(private api: ApiService, private route: ActivatedRoute, private router: Router) {}

  ngOnInit() {
    // /tareas?estado=ERROR abre ya filtrado (enlaces del panel).
    const estado = this.route.snapshot.queryParamMap.get('estado') as Estado | null;
    if (estado && ESTADOS.includes(estado)) this.estado = estado;
    // ?nueva=1&barricaId=N (desde el escáner) abre el alta con la barrica elegida.
    const params = this.route.snapshot.queryParamMap;
    if (params.get('nueva')) {
      this.openForm();
      this.form.barricaId = Number(params.get('barricaId')) || null;
      this.router.navigate([], { queryParams: { nueva: null, barricaId: null }, queryParamsHandling: 'merge', replaceUrl: true });
    }
    this.load(0);
    this.cargarBarricas();
    this.api.getPage<Vino>('vinos', 0, 1000).subscribe(p => this.vinos.set(p.content));
  }

  nombreEstado(e: Estado): string {
    return { PENDIENTE: 'Pendiente', EN_PROCESO: 'En proceso', COMPLETADA: 'Completada', ERROR: 'Error', CANCELADA: 'Cancelada' }[e];
  }

  nombreTipo(t: Tipo): string {
    return TIPOS.find(x => x.valor === t)?.nombre ?? t;
  }

  nombreBarrica(id: number | null): string {
    if (id === null) return '-';
    return this.barricas().find(b => b.id === id)?.nombre ?? `#${id}`;
  }

  nombreVino(id: number | null): string {
    if (id === null) return '-';
    return this.vinos().find(v => v.id === id)?.nombre ?? `#${id}`;
  }

  detalle(t: Tarea): string {
    switch (t.tipo) {
      case 'LLENADO': return `${this.nombreVino(t.vinoId)} · ${t.litros !== null ? t.litros + ' L' : 'hasta la capacidad'}`;
      case 'TRASIEGO': return `${t.litros !== null ? t.litros + ' L' : 'Todo'} a ${this.nombreBarrica(t.barricaDestinoId)}`;
      case 'EMBOTELLADO': return `${t.cantidadBotellas} botellas de ${t.litrosPorBotella ?? 0.75} L de ${this.nombreVino(t.vinoId)}`;
      default: return '';
    }
  }

  elegirEstado(e: Estado | null) {
    this.estado = e;
    this.load(0);
  }

  /** {@code limpiarAvisos} a false para conservar el resultado de una acción al recargar tras ella. */
  load(page: number, limpiarAvisos = true) {
    if (limpiarAvisos) { this.errorListado.set(null); this.aviso.set(null); }
    this.api.getPage<Tarea>('tareas', page, 20, { estado: this.estado, tipo: this.tipo, desde: this.desde, hasta: this.hasta })
      .subscribe({
        next: p => { this.page.set(p); this.items.set(p.content); this.currentPage.set(p.number); },
        error: err => this.errorListado.set(mensajeError(err, 'No se pudieron cargar las tareas'))
      });
  }

  /** La ejecución es síncrona: la respuesta ya trae COMPLETADA o ERROR con su detalle. */
  async ejecutar(t: Tarea) {
    const mensaje = `¿Ejecutar ahora la tarea de ${this.nombreTipo(t.tipo).toLowerCase()} sobre ${this.nombreBarrica(t.barricaId)}?`;
    if (!(await this.confirmacion.pedir(mensaje, { aceptar: 'Ejecutar' }))) return;
    this.accion(t, 'ejecutar', () => 'Tarea ejecutada.');
  }

  async cancelar(t: Tarea) {
    if (!(await this.confirmacion.pedir('¿Cancelar la tarea? No se ejecutará.', { aceptar: 'Cancelar tarea', peligro: true }))) return;
    this.accion(t, 'cancelar', () => 'Tarea cancelada.');
  }

  openForm() {
    this.form = this.formVacio();
    this.errorForm.set(null);
    this.cargarBarricas();  // los litros cambian al ejecutarse tareas
    this.showForm.set(true);
  }

  closeForm() { this.showForm.set(false); }

  cambiarTipo() {
    // Campos que el backend rechaza en otros tipos.
    if (this.form.tipo !== 'LLENADO') this.form.vinoId = null;
    if (this.form.tipo !== 'LLENADO' && this.form.tipo !== 'TRASIEGO') this.form.litros = null;
    if (this.form.tipo !== 'TRASIEGO') this.form.barricaDestinoId = null;
  }

  puedeGuardar(): boolean {
    return !!this.form.fechaProgramada && !!this.form.barricaId && (this.form.tipo !== 'LLENADO' || !!this.form.vinoId)
      && (this.form.tipo !== 'TRASIEGO' || (!!this.form.barricaDestinoId && this.form.barricaDestinoId !== this.form.barricaId));
  }

  guardar() {
    this.guardando.set(true);
    this.errorForm.set(null);
    this.api.post<Tarea>('tareas', this.form).subscribe({
      next: t => {
        this.guardando.set(false);
        this.closeForm();
        this.aviso.set(`Tarea programada para el ${new Date(t.fechaProgramada).toLocaleString()}.`);
        this.load(0, false);
      },
      error: err => {
        this.guardando.set(false);
        this.errorForm.set(mensajeError(err, 'No se pudo programar la tarea'));
      }
    });
  }

  private accion(t: Tarea, accion: 'ejecutar' | 'cancelar', mensaje: (r: Tarea) => string) {
    this.ocupada.set(t.id);
    this.aviso.set(null);
    this.errorListado.set(null);
    this.api.post<Tarea>(`tareas/${t.id}/${accion}`, {}).subscribe({
      next: r => {
        this.ocupada.set(null);
        // Un fallo de la operación no es un error HTTP: la tarea vuelve en ERROR con su detalle.
        if (r.estado === 'ERROR') this.errorListado.set(`La tarea ha fallado: ${r.errorDetalle ?? 'sin detalle'}`);
        else this.aviso.set(mensaje(r));
        this.load(this.currentPage(), false);
        this.cargarBarricas();
      },
      // 409 si otra ejecución ya la tomó o ya no está pendiente.
      error: err => {
        this.ocupada.set(null);
        this.errorListado.set(mensajeError(err));
        this.load(this.currentPage(), false);
      }
    });
  }

  private formVacio(): TareaForm {
    return { tipo: 'LLENADO', fechaProgramada: ahoraLocal(), barricaId: null, vinoId: null, litros: null, observaciones: null, barricaDestinoId: null };
  }

  private cargarBarricas() {
    this.api.getPage<Barrica>('barricas', 0, 1000).subscribe(p => this.barricas.set(p.content));
  }
}
