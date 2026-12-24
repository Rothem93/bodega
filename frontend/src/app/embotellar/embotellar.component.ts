import { Component, OnInit, signal, computed } from '@angular/core';
import { finalize } from 'rxjs';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

interface Vino { id: number; nombre: string; }
interface Barrica { id: number; nombre: string; cantidad: number; }
interface Corcho { id: number; nombre: string; cantidad: number; }
interface Canula { id: number; nombre: string; cantidad: number; }
interface Etiqueta { id: number; nombre: string; cantidad: number; posicion: string; }
interface OpcionTamano { nombre: string; litrosPorBotella: number; maxBotellas: number; }
interface OpcionBarrica { barrica: Barrica; tamanos: OpcionTamano[]; }
interface Opciones {
  vino: Vino; barricas: OpcionBarrica[];
  corchos: Corcho[]; canulas: Canula[];
  etiquetasDelanteras: Etiqueta[]; etiquetasTraseras: Etiqueta[];
}

@Component({
  selector: 'app-embotellar',
  standalone: true,
  imports: [CampoValidadoDirective, FormsModule, CommonModule, RouterLink],
  template: `
    <div class="card">
      <h2>Embotellado Inteligente</h2>

      <!-- Paso 1: Seleccionar vino -->
      <div class="form-group" style="max-width:400px; margin-bottom:20px">
        <label for="embotellar-vinoSeleccionado">Seleccionar Vino</label>
        <select id="embotellar-vinoSeleccionado" [(ngModel)]="vinoSeleccionado" (ngModelChange)="cargarOpciones($event)">
          <option [ngValue]="null">-- Seleccione un vino --</option>
          @for (v of vinos(); track v.id) {
            <option [ngValue]="v.id">{{ v.nombre }}</option>
          }
        </select>
      </div>

      @if (opciones()) {
        <!-- Paso 1b: un vino puede estar en varias barricas; se embotella de una -->
        @if (opciones()!.barricas.length === 0) {
          <div style="background:#fff3e0; padding:12px 16px; border-radius:8px; color:#e65100">
            Ningún recipiente contiene este vino con litros para embotellar.
          </div>
        } @else {
          <div class="form-group" style="max-width:400px; margin-bottom:12px">
            <label for="embotellar-barricaSeleccionada">Recipiente</label>
            <select id="embotellar-barricaSeleccionada" [(ngModel)]="barricaSeleccionada" (ngModelChange)="elegirBarrica()">
              <option [ngValue]="null">-- Seleccione un recipiente --</option>
              @for (o of opciones()!.barricas; track o.barrica.id) {
                <option [ngValue]="o">{{ o.barrica.nombre }} ({{ o.barrica.cantidad }} L)</option>
              }
            </select>
          </div>
        }

        @if (barricaSeleccionada) {
          <div style="background:#f5f0ff; padding:12px 16px; border-radius:8px; margin-bottom:20px">
            <strong>Recipiente:</strong> {{ barricaSeleccionada.barrica.nombre }} —
            <strong>Litros disponibles:</strong> <span style="font-size:18px; color:#6b2fa0">{{ barricaSeleccionada.barrica.cantidad }} L</span>
          </div>
          <!-- Paso 2: Seleccionar tamano -->
          <div class="form-row">
            <div class="form-group">
              <label for="embotellar-tamanoSeleccionado">Tamaño de botella</label>
              <select id="embotellar-tamanoSeleccionado" [(ngModel)]="tamanoSeleccionado" (ngModelChange)="recalcular()">
                <option [ngValue]="null">-- Seleccione tamaño --</option>
                @for (t of barricaSeleccionada.tamanos; track t.nombre) {
                  <option [ngValue]="t">{{ t.nombre }} (máx {{ t.maxBotellas }} botellas)</option>
                }
              </select>
            </div>
          </div>

          @if (tamanoSeleccionado) {
            <!-- Paso 3: Seleccionar materiales -->
            <div class="form-row">
              <div class="form-group">
                <label for="embotellar-corchoId">Corcho</label>
                <select id="embotellar-corchoId" [(ngModel)]="corchoId" (ngModelChange)="recalcular()">
                  <option [ngValue]="null">-- Seleccione --</option>
                  @for (c of opciones()!.corchos; track c.id) {
                    <option [ngValue]="c.id">{{ c.nombre }} ({{ c.cantidad }} uds)</option>
                  }
                </select>
              </div>
              <div class="form-group">
                <label for="embotellar-canulaId">Cánula</label>
                <select id="embotellar-canulaId" [(ngModel)]="canulaId" (ngModelChange)="recalcular()">
                  <option [ngValue]="null">-- Seleccione --</option>
                  @for (c of opciones()!.canulas; track c.id) {
                    <option [ngValue]="c.id">{{ c.nombre }} ({{ c.cantidad }} uds)</option>
                  }
                </select>
              </div>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label for="embotellar-etiquetaDelanteraId">Etiqueta Delantera</label>
                <select id="embotellar-etiquetaDelanteraId" [(ngModel)]="etiquetaDelanteraId" (ngModelChange)="recalcular()">
                  <option [ngValue]="null">-- Seleccione --</option>
                  @for (e of opciones()!.etiquetasDelanteras; track e.id) {
                    <option [ngValue]="e.id">{{ e.nombre }} ({{ e.cantidad }} uds)</option>
                  }
                </select>
              </div>
              <div class="form-group">
                <label for="embotellar-etiquetaTraseraId">Etiqueta Trasera</label>
                <select id="embotellar-etiquetaTraseraId" [(ngModel)]="etiquetaTraseraId" (ngModelChange)="recalcular()">
                  <option [ngValue]="null">-- Seleccione --</option>
                  @for (e of opciones()!.etiquetasTraseras; track e.id) {
                    <option [ngValue]="e.id">{{ e.nombre }} ({{ e.cantidad }} uds)</option>
                  }
                </select>
              </div>
            </div>

            <!-- Resultado -->
            @if (maxEfectivo() !== null) {
              <div style="background:#e8f5e9; padding:16px; border-radius:8px; margin:20px 0">
                <div style="font-size:14px; color:#2e7d32; margin-bottom:8px">
                  <strong>Máximo posible:</strong> {{ maxEfectivo() }} botellas
                  @if (limitadoPor()) {
                    <span style="font-size:12px; color:#666"> (limitado por {{ limitadoPor() }})</span>
                  }
                </div>
                <div class="form-row" style="align-items:end">
                  <div class="form-group">
                    <label for="embotellar-cantidadBotellas">Cantidad a embotellar</label>
                    <input id="embotellar-cantidadBotellas" type="number" [(ngModel)]="cantidadBotellas" [max]="maxEfectivo()!" min="1" style="max-width:150px">
                  </div>
                  <div class="form-group">
                    <button class="btn btn-primary" [disabled]="enviando() !== null || !puedeEmbotellar()" (click)="embotellar()" style="margin-bottom:2px">
                      {{ enviando() === 'embotellar' ? 'Embotellando…' : 'Embotellar ahora' }}
                    </button>
                  </div>
                </div>
                <!-- La tarea se ejecuta con el stock que haya en ese momento: si falta, queda en ERROR con el motivo. -->
                <div class="form-row" style="align-items:end; margin-top:8px">
                  <div class="form-group">
                    <label for="embotellar-fechaProgramada">O programar para</label>
                    <input id="embotellar-fechaProgramada" type="datetime-local" [(ngModel)]="fechaProgramada" style="max-width:220px">
                  </div>
                  <div class="form-group">
                    <button class="btn btn-secondary" [disabled]="enviando() !== null || !puedeEmbotellar() || !fechaProgramada" (click)="programar()" style="margin-bottom:2px">
                      {{ enviando() === 'programar' ? 'Programando…' : 'Programar' }}
                    </button>
                  </div>
                </div>
              </div>
            }
          }
        }

        @if (programada()) {
          <div style="background:#e3f2fd; padding:16px; border-radius:8px; margin-top:16px">
            Embotellado de <strong>{{ programada()!.cantidadBotellas }} botellas</strong> programado para el
            {{ programada()!.fechaProgramada | date:'dd/MM/yyyy HH:mm' }} · <a routerLink="/tareas">Ver tareas</a>
          </div>
        }
        @if (resultado()) {
          <div style="background:#e3f2fd; padding:16px; border-radius:8px; margin-top:16px">
            Embotellado completado: <strong>{{ resultado()!.cantidad }} botellas</strong> creadas (ID #{{ resultado()!.id }})
            @if (resultado()!.codigoBarras) { · código <code>{{ resultado()!.codigoBarras }}</code> }
          </div>
        }
        @if (error()) {
          <div style="background:#ffebee; color:#b71c1c; padding:16px; border-radius:8px; margin-top:16px">
            {{ error() }}
          </div>
        }
      }
    </div>
  `
})
export class EmbotellarComponent implements OnInit {
  vinos = signal<Vino[]>([]);
  opciones = signal<Opciones | null>(null);
  resultado = signal<any>(null);
  programada = signal<{ cantidadBotellas: number; fechaProgramada: string } | null>(null);
  fechaProgramada: string | null = null;
  error = signal<string | null>(null);
  /** Petición en marcha: bloquea los dos botones, que gastan el mismo vino y los mismos materiales. */
  readonly enviando = signal<'embotellar' | 'programar' | null>(null);

  vinoSeleccionado: number | null = null;
  barricaSeleccionada: OpcionBarrica | null = null;
  tamanoSeleccionado: OpcionTamano | null = null;
  corchoId: number | null = null;
  canulaId: number | null = null;
  etiquetaDelanteraId: number | null = null;
  etiquetaTraseraId: number | null = null;
  cantidadBotellas = 0;

  maxEfectivo = signal<number | null>(null);
  limitadoPor = signal<string | null>(null);

  constructor(private api: ApiService, private route: ActivatedRoute) {}

  ngOnInit() {
    this.api.getPage<Vino>('vinos', 0, 1000).subscribe(p => this.vinos.set(p.content));
    // ?vinoId=N (desde el escáner) entra con el vino elegido.
    const vinoId = Number(this.route.snapshot.queryParamMap.get('vinoId'));
    if (vinoId) { this.vinoSeleccionado = vinoId; this.cargarOpciones(vinoId); }
  }

  cargarOpciones(vinoId: number | null) {
    this.resetSeleccion();
    if (!vinoId) { this.opciones.set(null); this.barricaSeleccionada = null; return; }
    const barricaPrevia = this.barricaSeleccionada?.barrica.id;
    this.api.get<Opciones>(`acciones/embotellar/opciones?vinoId=${vinoId}`).subscribe(o => {
      this.opciones.set(o);
      // Tras embotellar se mantiene la barrica si sigue teniendo litros; con una sola, se elige sola.
      this.barricaSeleccionada = o.barricas.find(b => b.barrica.id === barricaPrevia)
        ?? (o.barricas.length === 1 ? o.barricas[0] : null);
    });
  }

  elegirBarrica() {
    this.tamanoSeleccionado = null;
    this.recalcular();
  }

  recalcular() {
    this.resultado.set(null);
    if (!this.tamanoSeleccionado) { this.maxEfectivo.set(null); this.limitadoPor.set(null); return; }

    const opts = this.opciones()!;
    let max = this.tamanoSeleccionado.maxBotellas;
    let limitante = 'litros en barrica';

    if (this.corchoId) {
      const corcho = opts.corchos.find(c => c.id === this.corchoId)!;
      if (corcho.cantidad < max) { max = corcho.cantidad; limitante = 'corchos'; }
    }
    if (this.canulaId) {
      const canula = opts.canulas.find(c => c.id === this.canulaId)!;
      if (canula.cantidad < max) { max = canula.cantidad; limitante = 'cánulas'; }
    }
    if (this.etiquetaDelanteraId) {
      const etq = opts.etiquetasDelanteras.find(e => e.id === this.etiquetaDelanteraId)!;
      if (etq.cantidad < max) { max = etq.cantidad; limitante = 'etiquetas delanteras'; }
    }
    if (this.etiquetaTraseraId) {
      const etq = opts.etiquetasTraseras.find(e => e.id === this.etiquetaTraseraId)!;
      if (etq.cantidad < max) { max = etq.cantidad; limitante = 'etiquetas traseras'; }
    }

    this.maxEfectivo.set(max);
    this.limitadoPor.set(limitante);
    this.cantidadBotellas = max;
  }

  puedeEmbotellar(): boolean {
    return !!this.vinoSeleccionado && !!this.barricaSeleccionada && !!this.tamanoSeleccionado &&
      !!this.corchoId && !!this.canulaId &&
      !!this.etiquetaDelanteraId && !!this.etiquetaTraseraId &&
      this.cantidadBotellas > 0 && this.cantidadBotellas <= (this.maxEfectivo() ?? 0);
  }

  embotellar() {
    if (this.enviando()) return;
    this.enviando.set('embotellar');
    const body = {
      vinoId: this.vinoSeleccionado,
      barricaId: this.barricaSeleccionada!.barrica.id,
      cantidadBotellas: this.cantidadBotellas,
      corchoId: this.corchoId,
      canulaId: this.canulaId,
      etiquetaDelanteraId: this.etiquetaDelanteraId,
      etiquetaTraseraId: this.etiquetaTraseraId,
      // El tipo de uva y el de vino los toma el backend del propio vino.
      litrosPorBotella: this.tamanoSeleccionado!.litrosPorBotella
    };
    this.error.set(null);
    this.api.post<any>('acciones/embotellar', body).pipe(finalize(() => this.enviando.set(null))).subscribe({
      next: res => {
        // Recargar opciones para ver stocks actualizados; el resultado se fija después porque la recarga lo limpia.
        this.cargarOpciones(this.vinoSeleccionado);
        this.resultado.set(res);
      },
      // El backend responde con ProblemDetail: stock insuficiente, etiqueta en la posición equivocada…
      error: err => {
        this.resultado.set(null);
        this.error.set(mensajeError(err, 'No se pudo embotellar'));
      }
    });
  }

  /** Crea una tarea EMBOTELLADO con lo elegido; el planificador la ejecuta a su hora. */
  programar() {
    if (this.enviando()) return;
    this.enviando.set('programar');
    const body = {
      tipo: 'EMBOTELLADO',
      fechaProgramada: this.fechaProgramada,
      barricaId: this.barricaSeleccionada!.barrica.id,
      vinoId: this.vinoSeleccionado,
      cantidadBotellas: this.cantidadBotellas,
      litrosPorBotella: this.tamanoSeleccionado!.litrosPorBotella,
      corchoId: this.corchoId,
      canulaId: this.canulaId,
      etiquetaDelanteraId: this.etiquetaDelanteraId,
      etiquetaTraseraId: this.etiquetaTraseraId
    };
    this.error.set(null);
    this.api.post<{ cantidadBotellas: number; fechaProgramada: string }>('tareas', body).pipe(finalize(() => this.enviando.set(null))).subscribe({
      next: t => {
        // Se vacía la selección para que otra pulsación no programe el mismo embotellado dos veces.
        this.resetSeleccion();
        this.fechaProgramada = null;
        this.programada.set(t);
      },
      error: err => { this.programada.set(null); this.error.set(mensajeError(err, 'No se pudo programar el embotellado')); }
    });
  }

  private resetSeleccion() {
    this.tamanoSeleccionado = null;
    this.corchoId = null;
    this.canulaId = null;
    this.etiquetaDelanteraId = null;
    this.etiquetaTraseraId = null;
    this.cantidadBotellas = 0;
    this.maxEfectivo.set(null);
    this.limitadoPor.set(null);
    this.resultado.set(null);
    this.programada.set(null);
  }
}
