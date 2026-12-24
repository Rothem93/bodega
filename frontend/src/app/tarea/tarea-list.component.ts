import { Component, OnInit, computed, signal, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../auth/auth.service';
import { SiAdminDirective } from '../auth/si-admin.directive';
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
  recurrenteId?: number | null;
  corchoId?: number | null; canulaId?: number | null; etiquetaDelanteraId?: number | null; etiquetaTraseraId?: number | null;
}
type Unidad = 'DIAS' | 'SEMANAS' | 'MESES';
type Vista = 'LISTA' | 'MES' | 'SEMANA';
interface Regla {
  id: number; tipo: Tipo; barricaId: number; barricaDestinoId: number | null; vinoId: number | null; litros: number | null;
  observaciones: string | null; cadaN: number; unidad: Unidad; proxima: string; hasta: string | null; activa: boolean;
}
interface Dia { fecha: string; numero: number; delMes: boolean; hoy: boolean; tareas: Tarea[]; }
interface Barrica { id: number; nombre: string; capacidad: number; cantidad: number; vinoId: number | null; }
interface Vino { id: number; nombre: string; }
interface TareaForm {
  tipo: Tipo; fechaProgramada: string; barricaId: number | null; vinoId: number | null;
  litros: number | null; observaciones: string | null; barricaDestinoId: number | null;
  /** Solo al editar un embotellado. */
  cantidadBotellas: number | null;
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

const UNIDADES: { valor: Unidad; nombre: string; singular: string }[] = [
  { valor: 'DIAS', nombre: 'días', singular: 'día' },
  { valor: 'SEMANAS', nombre: 'semanas', singular: 'semana' },
  { valor: 'MESES', nombre: 'meses', singular: 'mes' },
];
const DIAS_SEMANA = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom'];

/** Fecha local yyyy-MM-dd (no UTC). */
export function fechaLocal(d: Date): string { return d.toLocaleDateString('sv'); }

/** Lunes de la semana de la fecha dada. */
export function lunes(d: Date): Date {
  const r = new Date(d.getFullYear(), d.getMonth(), d.getDate());
  r.setDate(r.getDate() - ((r.getDay() + 6) % 7));
  return r;
}

/** Fecha y hora local en el formato de un input datetime-local (yyyy-MM-ddTHH:mm). */
function ahoraLocal(): string {
  const d = new Date();
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
  return d.toISOString().slice(0, 16);
}

@Component({
  selector: 'app-tarea-list',
  standalone: true,
  imports: [CampoValidadoDirective, FichaModalComponent, FormsModule, CommonModule, RouterLink, SiAdminDirective],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px; gap:8px">
        <h2>Tareas programadas</h2>
        <div style="display:flex; gap:8px">
          <button class="btn btn-secondary" (click)="load(currentPage())" title="El planificador ejecuta las pendientes cada minuto">Actualizar</button>
          <button *siAdmin class="btn btn-primary" data-guia="tareas-nueva" (click)="openForm()">+ Programar tarea</button>
        </div>
      </div>

      <div class="chips" role="group" aria-label="Vista" data-guia="tareas-vistas">
        @for (v of vistas; track v.valor) {
          <button type="button" class="chip" [class.active]="vista() === v.valor" [attr.aria-pressed]="vista() === v.valor" (click)="elegirVista(v.valor)">{{ v.nombre }}</button>
        }
      </div>
      <div class="chips" data-guia="tareas-estados">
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
        @if (vista() === 'LISTA') {
          <div class="form-group"><label for="tarea-desde">Desde</label><input id="tarea-desde" type="date" [(ngModel)]="desde" (ngModelChange)="load(0)"></div>
          <div class="form-group"><label for="tarea-hasta">Hasta</label><input id="tarea-hasta" type="date" [(ngModel)]="hasta" (ngModelChange)="load(0)"></div>
        }
      </div>

      @if (aviso()) { <div class="alert alert-success" role="status">{{ aviso() }}</div> }
      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }

      @if (vista() !== 'LISTA') {
        <div class="cal-nav">
          <button type="button" class="btn btn-secondary btn-sm" (click)="mover(-1)" [attr.aria-label]="vista() === 'MES' ? 'Mes anterior' : 'Semana anterior'">‹</button>
          <button type="button" class="btn btn-secondary btn-sm" (click)="irAHoy()">Hoy</button>
          <button type="button" class="btn btn-secondary btn-sm" (click)="mover(1)" [attr.aria-label]="vista() === 'MES' ? 'Mes siguiente' : 'Semana siguiente'">›</button>
          <h3 class="cal-titulo" aria-live="polite">{{ tituloCalendario() }}</h3>
        </div>
        <div class="calendario" [class.semana]="vista() === 'SEMANA'" role="grid" [attr.aria-label]="tituloCalendario()">
          <div class="cal-fila cal-cabecera" role="row">
            @for (d of diasSemana; track d) { <div role="columnheader">{{ d }}</div> }
          </div>
          @for (semana of semanas(); track $index) {
            <div class="cal-fila" role="row">
              @for (dia of semana; track dia.fecha) {
                <div class="cal-dia" role="gridcell" [class.fuera]="!dia.delMes" [class.hoy]="dia.hoy" [attr.aria-label]="(dia.fecha | date:'EEEE d MMMM') + ': ' + dia.tareas.length + ' tareas'">
                  <div class="cal-numero">{{ dia.numero }}</div>
                  @for (t of dia.tareas; track t.id) {
                    @if (editable(t)) {
                      <button type="button" class="cal-tarea badge-{{ t.estado }}" (click)="editar(t)" [title]="'Editar · ' + tituloTarea(t)"><ng-container [ngTemplateOutlet]="resumenTarea" [ngTemplateOutletContext]="{ $implicit: t }" /></button>
                    } @else {
                      <div class="cal-tarea badge-{{ t.estado }}" [title]="tituloTarea(t)"><ng-container [ngTemplateOutlet]="resumenTarea" [ngTemplateOutletContext]="{ $implicit: t }" /></div>
                    }
                  }
                </div>
              }
            </div>
          }
        </div>
        <ng-template #resumenTarea let-t>{{ t.fechaProgramada | date:'HH:mm' }} {{ nombreTipo(t.tipo) }}@if (vista() === 'SEMANA') { · {{ nombreBarrica(t.barricaId) }} }@if (t.recurrenteId) { <span aria-label="se repite">↻</span> }</ng-template>
        <p class="leyenda">
          @for (e of estados; track e) { <span class="badge badge-{{ e }}">{{ nombreEstado(e) }}</span> }
        </p>
      } @else {
      <div class="table-responsive"><table>
        <thead><tr><th>Programada</th><th>Tipo</th><th>Estado</th><th>Recipiente</th><th style="min-width:200px">Detalle</th><th>Ejecutada</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (t of items(); track t.id) {
            <tr>
              <td>{{ t.fechaProgramada | date:'dd/MM/yyyy HH:mm' }}</td>
              <td>{{ nombreTipo(t.tipo) }}@if (t.recurrenteId) { <span title="Se repite" aria-label="se repite"> ↻</span> }</td>
              <td><span class="badge badge-{{ t.estado }}">{{ nombreEstado(t.estado) }}</span></td>
              <td>{{ nombreBarrica(t.barricaId) }}</td>
              <td>
                {{ detalle(t) }}
                @if (t.observaciones) { <div style="color:#888; font-size:12px">{{ t.observaciones }}</div> }
                @if (t.errorDetalle) { <div style="color:#c62828; font-size:12px; margin-top:4px">{{ t.errorDetalle }}</div> }
              </td>
              <td>{{ t.fechaEjecucion ? (t.fechaEjecucion | date:'dd/MM/yyyy HH:mm') : '-' }}</td>
              <td style="white-space:nowrap">
                @if (editable(t)) {
                  @if (t.tipo === 'QUIMICOS_CONTROLES') {
                    <a class="btn btn-success btn-sm" routerLink="/analisis" [queryParams]="{ nueva: 1, barricaId: t.barricaId, tareaId: t.id }" style="text-decoration:none">Registrar resultado</a>
                  } @else {
                    <button class="btn btn-success btn-sm" (click)="ejecutar(t)" [disabled]="ocupada() === t.id">Ejecutar ahora</button>
                  }
                  <button class="btn btn-secondary btn-sm" (click)="editar(t)" [disabled]="ocupada() === t.id" style="margin-left:4px">Editar</button>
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
      }
    </div>

    @if (reglas().length) {
      <div class="card">
        <h2>Tareas que se repiten</h2>
        <div class="table-responsive"><table>
          <thead><tr><th>Tipo</th><th>Recipiente</th><th>Cada</th><th>Próxima</th><th>Hasta</th><th>Estado</th><th>Acciones</th></tr></thead>
          <tbody>
            @for (r of reglas(); track r.id) {
              <tr>
                <td>{{ nombreTipo(r.tipo) }}@if (r.observaciones) { <div style="color:#888; font-size:12px">{{ r.observaciones }}</div> }</td>
                <td>{{ nombreBarrica(r.barricaId) }}</td>
                <td>{{ textoCada(r.cadaN, r.unidad) }}</td>
                <td>{{ r.activa ? (r.proxima | date:'dd/MM/yyyy HH:mm') : '-' }}</td>
                <td>{{ r.hasta ? (r.hasta | date:'dd/MM/yyyy') : 'Sin fin' }}</td>
                <td><span class="badge" [class.badge-COMPLETADA]="r.activa" [class.badge-CANCELADA]="!r.activa">{{ r.activa ? 'Activa' : 'Parada' }}</span></td>
                <td>
                  <button *siAdmin class="btn btn-secondary btn-sm" (click)="activar(r, !r.activa)" [disabled]="ocupadaRegla() === r.id">{{ r.activa ? 'Parar' : 'Reanudar' }}</button>
                </td>
              </tr>
            }
          </tbody>
        </table></div>
        <p style="font-size:13px; color:#666">Se genera la siguiente cuando la actual se completa o se cancela (como mucho una pendiente por regla). Una hecha con retraso no adelanta las siguientes: van en la siguiente fecha de su cadencia.</p>
      </div>
    }

    @if (showForm()) {
      <app-ficha-modal (cerrar)="closeForm()">
        <h3>{{ editando() ? 'Editar tarea' : 'Programar tarea' }}</h3>
        @if (editando()?.recurrenteId) {
          <p style="font-size:13px; color:#666">Esta tarea se repite: el cambio vale solo para esta, no para las siguientes.</p>
        }
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-row">
            <div class="form-group"><label for="tarea-tipo-2">Tipo *</label>
              <select id="tarea-tipo-2" [(ngModel)]="form.tipo" name="tipo" (ngModelChange)="cambiarTipo()" [disabled]="editando()?.tipo === 'EMBOTELLADO'">
                @for (t of tiposForm(); track t.valor) { <option [ngValue]="t.valor">{{ t.nombre }}</option> }
              </select>
            </div>
            <div class="form-group"><label for="tarea-fechaProgramada">Fecha y hora *</label>
              <input id="tarea-fechaProgramada" type="datetime-local" [(ngModel)]="form.fechaProgramada" name="fechaProgramada" required>
            </div>
          </div>

          @if (form.tipo === 'EMBOTELLADO' && !editando()) {
            <!-- El embotellado necesita barrica, tamaño y materiales con stock: lo calcula el asistente. -->
            <div class="alert alert-info">
              Los embotellados se programan desde el asistente, que calcula las botellas posibles con el vino, la barrica y los materiales elegidos.
            </div>
            <a class="btn btn-primary" routerLink="/embotellar" style="text-decoration:none">Ir al asistente de embotellado</a>
          } @else {
            @if (form.tipo === 'EMBOTELLADO') {
              <div class="form-group"><label for="tarea-cantidadBotellas">Botellas *</label>
                <input id="tarea-cantidadBotellas" type="number" min="1" step="1" [(ngModel)]="form.cantidadBotellas" name="cantidadBotellas" required>
                <small style="color:#666">De {{ editando()!.litrosPorBotella ?? 0.75 }} L, de {{ nombreVino(form.vinoId) }} en {{ nombreBarrica(form.barricaId) }}. Para cambiar el vino, el recipiente o los materiales, cancela la tarea y prográmala otra vez desde el asistente.</small>
              </div>
            } @else {
            <div class="form-group"><label for="tarea-barricaId">Recipiente *</label>
              <select id="tarea-barricaId" [(ngModel)]="form.barricaId" name="barricaId" required>
                <option [ngValue]="null">-- Seleccione un recipiente --</option>
                @for (b of barricas(); track b.id) {
                  <option [ngValue]="b.id">{{ b.nombre }} · {{ b.cantidad }} / {{ b.capacidad }} L{{ b.vinoId ? ' · ' + nombreVino(b.vinoId) : '' }}</option>
                }
              </select>
            </div>
            }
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
            @if (!editando()) {
            <fieldset class="repetir">
              <legend><label class="check"><input type="checkbox" [(ngModel)]="repetir" name="repetir"> Repetir</label></legend>
              @if (repetir) {
                <div class="form-row" style="grid-template-columns: repeat(3, 1fr)">
                  <div class="form-group"><label for="tarea-cadaN">Cada *</label>
                    <input id="tarea-cadaN" type="number" min="1" max="365" step="1" [(ngModel)]="cadaN" name="cadaN" required>
                  </div>
                  <div class="form-group"><label for="tarea-unidad">Unidad *</label>
                    <select id="tarea-unidad" [(ngModel)]="unidad" name="unidad" required>
                      @for (u of unidades; track u.valor) { <option [ngValue]="u.valor">{{ u.nombre }}</option> }
                    </select>
                  </div>
                  <div class="form-group"><label for="tarea-repetirHasta">Hasta</label>
                    <input id="tarea-repetirHasta" type="date" [(ngModel)]="repetirHasta" name="repetirHasta" [min]="form.fechaProgramada.slice(0, 10)">
                  </div>
                </div>
                <small style="color:#666">Se crea la primera ahora y cada siguiente cuando la anterior se completa o se cancela.</small>
              }
            </fieldset>
            }
            @if (errorForm()) { <div class="alert alert-error" role="alert">{{ errorForm() }}</div> }
            <div style="display:flex; gap:8px; margin-top:16px">
              <button type="submit" class="btn btn-primary" [disabled]="guardando() || !puedeGuardar()">{{ editando() ? 'Guardar' : 'Programar' }}</button>
              <button type="button" class="btn btn-secondary" (click)="closeForm()">Cancelar</button>
            </div>
          }
        </form>
      </app-ficha-modal>
    }
  `,
  styles: [`
    .cal-nav { display: flex; align-items: center; gap: 6px; margin: 8px 0; }
    .cal-titulo { margin: 0 0 0 8px; font-size: 16px; }
    .calendario { border: 1px solid #ddd; border-radius: 6px; overflow: hidden; }
    .cal-fila { display: grid; grid-template-columns: repeat(7, minmax(0, 1fr)); }
    .cal-cabecera div { padding: 4px; font-size: 12px; font-weight: 600; text-align: center; background: #f5f5f5; }
    .cal-dia { min-height: 84px; padding: 4px; border-top: 1px solid #eee; border-left: 1px solid #eee; font-size: 12px; overflow: hidden; }
    .cal-dia:first-child { border-left: none; }
    .semana .cal-dia { min-height: 220px; }
    .cal-dia.fuera { background: #fafafa; color: #aaa; }
    .cal-dia.hoy .cal-numero { background: #6b2fa0; color: #fff; border-radius: 999px; display: inline-block; min-width: 22px; text-align: center; }
    .cal-numero { font-weight: 600; margin-bottom: 2px; }
    .cal-tarea { border-radius: 4px; padding: 1px 4px; margin-top: 2px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
    button.cal-tarea { display: block; width: 100%; border: none; font: inherit; text-align: left; cursor: pointer; }
    .semana .cal-tarea { white-space: normal; }
    .leyenda { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 8px; }
    .repetir { border: 1px solid #ddd; border-radius: 6px; padding: 6px 12px; margin-top: 8px; }
    .repetir legend { padding: 0 4px; }
    .check { display: inline-flex; gap: 6px; align-items: center; font-weight: 600; }
    .check input { width: auto; flex: none; margin: 0; }
    @media (max-width: 600px) {
      .cal-dia { min-height: 56px; padding: 2px; font-size: 11px; }
      .cal-tarea { font-size: 10px; }
      .semana .cal-fila:not(.cal-cabecera) { grid-template-columns: 1fr; }
      .semana .cal-cabecera { display: none; }
      .semana .cal-dia { min-height: 0; border-left: none; }
    }
  `]
})
export class TareaListComponent implements OnInit {
  readonly estados = ESTADOS;
  readonly tipos = TIPOS;
  readonly unidades = UNIDADES;
  readonly diasSemana = DIAS_SEMANA;
  readonly vistas: { valor: Vista; nombre: string }[] = [
    { valor: 'LISTA', nombre: 'Lista' }, { valor: 'MES', nombre: 'Mes' }, { valor: 'SEMANA', nombre: 'Semana' },
  ];

  readonly vista = signal<Vista>('LISTA');
  /** Un día del mes o de la semana que se ve en el calendario. */
  readonly referencia = signal(new Date());
  readonly tareasCalendario = signal<Tarea[]>([]);
  readonly reglas = signal<Regla[]>([]);
  readonly ocupadaRegla = signal<number | null>(null);

  repetir = false;
  cadaN = 1;
  unidad: Unidad = 'SEMANAS';
  repetirHasta: string | null = null;

  /** Primer y último día visibles (semanas completas de lunes a domingo). */
  readonly rango = computed(() => {
    const ref = this.referencia();
    if (this.vista() === 'SEMANA') {
      const inicio = lunes(ref);
      const fin = new Date(inicio); fin.setDate(fin.getDate() + 6);
      return { inicio, fin };
    }
    const inicio = lunes(new Date(ref.getFullYear(), ref.getMonth(), 1));
    const ultimo = new Date(ref.getFullYear(), ref.getMonth() + 1, 0);
    const fin = lunes(ultimo); fin.setDate(fin.getDate() + 6);
    return { inicio, fin };
  });

  readonly semanas = computed<Dia[][]>(() => {
    const { inicio, fin } = this.rango();
    const mes = this.referencia().getMonth();
    const hoy = fechaLocal(new Date());
    const porDia = new Map<string, Tarea[]>();
    for (const t of this.tareasCalendario()) {
      const clave = t.fechaProgramada.slice(0, 10);
      porDia.set(clave, [...(porDia.get(clave) ?? []), t]);
    }
    const semanas: Dia[][] = [];
    for (const d = new Date(inicio); d <= fin; d.setDate(d.getDate() + 1)) {
      if ((d.getDay() + 6) % 7 === 0) semanas.push([]);
      const fecha = fechaLocal(d);
      semanas[semanas.length - 1].push({
        fecha, numero: d.getDate(), delMes: this.vista() === 'SEMANA' || d.getMonth() === mes, hoy: fecha === hoy,
        tareas: (porDia.get(fecha) ?? []).sort((a, b) => a.fechaProgramada.localeCompare(b.fechaProgramada)),
      });
    }
    return semanas;
  });

  readonly tituloCalendario = computed(() => {
    const { inicio, fin } = this.rango();
    if (this.vista() === 'SEMANA') {
      const f = (d: Date) => d.toLocaleDateString('es-ES', { day: 'numeric', month: 'short' });
      return `Semana del ${f(inicio)} al ${f(fin)}`;
    }
    const texto = this.referencia().toLocaleDateString('es-ES', { month: 'long', year: 'numeric' });
    return texto.charAt(0).toUpperCase() + texto.slice(1);
  });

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
  /** Tarea pendiente que se edita; nula al programar una nueva. */
  readonly editando = signal<Tarea | null>(null);
  guardando = signal(false);
  errorForm = signal<string | null>(null);
  form: TareaForm = this.formVacio();

  readonly auth = inject(AuthService);
  private readonly confirmacion = inject(ConfirmacionService);
  constructor(private api: ApiService, private route: ActivatedRoute, private router: Router) {}

  ngOnInit() {
    // /tareas?estado=ERROR abre ya filtrado (enlaces del panel).
    const estado = this.route.snapshot.queryParamMap.get('estado') as Estado | null;
    if (estado && ESTADOS.includes(estado)) this.estado = estado;
    // ?nueva=1&barricaId=N (desde el escáner) abre el alta con la barrica elegida.
    const params = this.route.snapshot.queryParamMap;
    if (params.get('nueva') && this.auth.esAdmin()) {
      this.openForm();
      this.form.barricaId = Number(params.get('barricaId')) || null;
      this.router.navigate([], { queryParams: { nueva: null, barricaId: null }, queryParamsHandling: 'merge', replaceUrl: true });
    }
    this.load(0);
    this.cargarReglas();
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

  tituloTarea(t: Tarea): string {
    return [this.nombreEstado(t.estado), this.nombreBarrica(t.barricaId), t.observaciones].filter(Boolean).join(' · ');
  }

  /** Solo se tocan las pendientes, y solo el administrador. */
  editable(t: Tarea): boolean { return t.estado === 'PENDIENTE' && this.auth.esAdmin(); }

  /** Al editar otra tarea no se puede pasar a embotellado: sus datos los calcula el asistente. */
  tiposForm() {
    const e = this.editando();
    return e && e.tipo !== 'EMBOTELLADO' ? TIPOS.filter(t => t.valor !== 'EMBOTELLADO') : TIPOS;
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

  elegirVista(v: Vista) {
    this.vista.set(v);
    this.load(0);
  }

  mover(paso: number) {
    const r = new Date(this.referencia());
    if (this.vista() === 'MES') r.setMonth(r.getMonth() + paso, 1);
    else r.setDate(r.getDate() + 7 * paso);
    this.referencia.set(r);
    this.load(0);
  }

  irAHoy() {
    this.referencia.set(new Date());
    this.load(0);
  }

  textoCada(n: number, unidad: Unidad): string {
    const u = UNIDADES.find(x => x.valor === unidad)!;
    return n === 1 ? `Cada ${u.singular}` : `Cada ${n} ${u.nombre}`;
  }

  activar(r: Regla, activa: boolean) {
    this.ocupadaRegla.set(r.id);
    this.api.post<Regla>(`tareas/recurrentes/${r.id}/${activa ? 'activar' : 'desactivar'}`, {}).subscribe({
      next: actualizada => {
        this.ocupadaRegla.set(null);
        this.reglas.update(lista => lista.map(x => x.id === actualizada.id ? actualizada : x));
      },
      error: err => { this.ocupadaRegla.set(null); this.errorListado.set(mensajeError(err)); },
    });
  }

  /** {@code limpiarAvisos} a false para conservar el resultado de una acción al recargar tras ella. */
  load(page: number, limpiarAvisos = true) {
    if (limpiarAvisos) { this.errorListado.set(null); this.aviso.set(null); }
    if (this.vista() !== 'LISTA') {
      // El calendario pide todas las del rango visible (con los filtros de estado y tipo).
      const { inicio, fin } = this.rango();
      this.api.getPage<Tarea>('tareas', 0, 500, { estado: this.estado, tipo: this.tipo, desde: fechaLocal(inicio), hasta: fechaLocal(fin) })
        .subscribe({
          next: p => this.tareasCalendario.set(p.content),
          error: err => this.errorListado.set(mensajeError(err, 'No se pudieron cargar las tareas'))
        });
      return;
    }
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
    this.editando.set(null);
    this.form = this.formVacio();
    this.repetir = false;
    this.cadaN = 1;
    this.unidad = 'SEMANAS';
    this.repetirHasta = null;
    this.errorForm.set(null);
    this.cargarBarricas();  // los litros cambian al ejecutarse tareas
    this.showForm.set(true);
  }

  editar(t: Tarea) {
    this.openForm();
    this.editando.set(t);
    this.form = {
      tipo: t.tipo, fechaProgramada: t.fechaProgramada.slice(0, 16), barricaId: t.barricaId, vinoId: t.vinoId,
      litros: t.litros, observaciones: t.observaciones, barricaDestinoId: t.barricaDestinoId ?? null,
      cantidadBotellas: t.cantidadBotellas,
    };
  }

  closeForm() { this.showForm.set(false); }

  cambiarTipo() {
    // Campos que el backend rechaza en otros tipos.
    if (this.form.tipo !== 'LLENADO') this.form.vinoId = null;
    if (this.form.tipo !== 'LLENADO' && this.form.tipo !== 'TRASIEGO') this.form.litros = null;
    if (this.form.tipo !== 'TRASIEGO') this.form.barricaDestinoId = null;
  }

  puedeGuardar(): boolean {
    if (this.form.tipo === 'EMBOTELLADO') return !!this.form.fechaProgramada && !!this.form.cantidadBotellas;
    return !!this.form.fechaProgramada && !!this.form.barricaId && (this.form.tipo !== 'LLENADO' || !!this.form.vinoId)
      && (this.form.tipo !== 'TRASIEGO' || (!!this.form.barricaDestinoId && this.form.barricaDestinoId !== this.form.barricaId));
  }

  guardar() {
    this.guardando.set(true);
    this.errorForm.set(null);
    const editada = this.editando();
    if (editada) { this.guardarEdicion(editada); return; }
    const peticion: Observable<unknown> = this.repetir
      ? this.api.post<Regla>('tareas/recurrentes', { tarea: this.form, cadaN: this.cadaN, unidad: this.unidad, hasta: this.repetirHasta || null })
      : this.api.post<Tarea>('tareas', this.form);
    peticion.subscribe({
      next: () => {
        this.guardando.set(false);
        this.closeForm();
        const cuando = new Date(this.form.fechaProgramada).toLocaleString();
        this.aviso.set(this.repetir ? `Tarea programada para el ${cuando}; se repetirá ${this.textoCada(this.cadaN, this.unidad).toLowerCase()}.`
          : `Tarea programada para el ${cuando}.`);
        this.load(0, false);
        if (this.repetir) this.cargarReglas();
      },
      error: err => {
        this.guardando.set(false);
        this.errorForm.set(mensajeError(err, 'No se pudo programar la tarea'));
      }
    });
  }

  private guardarEdicion(t: Tarea) {
    // El embotellado conserva los materiales y el tamaño con los que se programó.
    const embotellado = t.tipo === 'EMBOTELLADO' ? {
      litrosPorBotella: t.litrosPorBotella, corchoId: t.corchoId, canulaId: t.canulaId,
      etiquetaDelanteraId: t.etiquetaDelanteraId, etiquetaTraseraId: t.etiquetaTraseraId,
    } : {};
    this.api.put<Tarea>(`tareas/${t.id}`, { ...this.form, ...embotellado }).subscribe({
      next: r => {
        this.guardando.set(false);
        this.closeForm();
        this.aviso.set(`Tarea cambiada: ${this.nombreTipo(r.tipo).toLowerCase()} el ${new Date(r.fechaProgramada).toLocaleString()}.`);
        this.load(this.currentPage(), false);
      },
      // 409 si el planificador la ejecutó mientras se editaba.
      error: err => {
        this.guardando.set(false);
        this.errorForm.set(mensajeError(err, 'No se pudo cambiar la tarea'));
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
    return { tipo: 'LLENADO', fechaProgramada: ahoraLocal(), barricaId: null, vinoId: null, litros: null, observaciones: null, barricaDestinoId: null, cantidadBotellas: null };
  }

  private cargarReglas() {
    this.api.get<Regla[]>('tareas/recurrentes').subscribe(r => this.reglas.set(r));
  }

  private cargarBarricas() {
    this.api.getPage<Barrica>('barricas', 0, 1000).subscribe(p => this.barricas.set(p.content));
  }
}
