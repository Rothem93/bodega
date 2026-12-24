import { AfterViewInit, Component, computed, signal, viewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { SiAdminDirective } from '../auth/si-admin.directive';
import { ApiService, mensajeError } from '../shared/api.service';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { RUTA_POR_TIPO } from '../shared/rutas';
import { LectorCodigoComponent } from '../shared/lector-codigo.component';
import { esMaterial } from '../shared/stock';

@Component({
  selector: 'app-scanner',
  standalone: true,
  imports: [LectorCodigoComponent, CommonModule, RouterLink, SiAdminDirective],
  template: `
    <div class="card">
      <h2>Escanear Código de Barras</h2>
      <p style="color: #666; margin: 8px 0 16px">Escanea un código de barras con la cámara o ingresa el código manualmente.</p>

      <app-lector-codigo prefijo="scanner" (leido)="buscar($event)" />

      @if (error()) {
        <div class="alert alert-error" role="alert" style="margin-top: 16px">{{ error() }}</div>
      }
      @if (sinFicha(); as codigo) {
        <a class="btn btn-primary" style="margin-top: 12px; text-decoration: none" routerLink="/recepcion" [queryParams]="{ codigo }">Es un material: recibirlo</a>
      }

      @if (resultado()) {
        <div class="card" style="margin-top: 16px; border-left: 4px solid #6b2fa0">
          <div style="display: flex; justify-content: space-between; align-items: center">
            <div>
              <span class="badge badge-{{ resultado()!.tipo }}">{{ resultado()!.tipo | uppercase }}</span>
              <strong style="margin-left: 8px; font-size: 18px">{{ resultado()!.nombre }}</strong>
            </div>
            <div style="display:flex; gap:8px; flex-wrap:wrap; justify-content:flex-end">
              <!-- Acción habitual según lo escaneado, además de abrir su ficha. -->
              @if (esMaterial()) {
                <a class="btn btn-success btn-sm" routerLink="/recepcion" [queryParams]="{ codigo: codigoLeido() }">Dar entrada</a>
              }
              @switch (resultado()!.tipo) {
                @case ('botella') {
                  <button *siAdmin class="btn btn-success btn-sm" (click)="vender()">Vender</button>
                  <a class="btn btn-secondary btn-sm" routerLink="/trazabilidad" [queryParams]="{ botellaId: resultado()!.id }">Trazabilidad</a>
                }
                @case ('barrica') {
                  <button *siAdmin class="btn btn-success btn-sm" (click)="programarTarea()">Programar tarea</button>
                  <a *siAdmin class="btn btn-secondary btn-sm" routerLink="/operaciones" [queryParams]="{ origen: resultado()!.id }">Trasegar</a>
                  <a *siAdmin class="btn btn-secondary btn-sm" routerLink="/operaciones" [queryParams]="{ accion: 'relleno', destino: resultado()!.id }">Rellenar</a>
                  <a *siAdmin class="btn btn-secondary btn-sm" routerLink="/operaciones" [queryParams]="{ accion: 'merma', origen: resultado()!.id }">Merma</a>
                  <a *siAdmin class="btn btn-secondary btn-sm" routerLink="/analisis" [queryParams]="{ nueva: 1, barricaId: resultado()!.id }">Análisis</a>
                  <a class="btn btn-secondary btn-sm" routerLink="/trazabilidad" [queryParams]="{ barricaId: resultado()!.id }">Historial</a>
                }
                @case ('vino') {
                  <button *siAdmin class="btn btn-success btn-sm" (click)="embotellar()">Embotellar</button>
                  <a class="btn btn-secondary btn-sm" routerLink="/trazabilidad" [queryParams]="{ vinoId: resultado()!.id }">Historial</a>
                }
              }
              <button class="btn btn-primary btn-sm" (click)="irADetalle()">Ver ficha</button>
            </div>
          </div>
          <div style="margin-top: 12px">
            <pre style="background: #f5f5f5; padding: 12px; border-radius: 4px; overflow-x: auto; font-size: 13px">{{ resultado()!.detalle | json }}</pre>
          </div>
        </div>
      }
    </div>
  `
})
export class ScannerComponent implements AfterViewInit {
  private readonly lector = viewChild.required(LectorCodigoComponent);
  error = signal('');
  resultado = signal<{ tipo: string; id: number; nombre: string; detalle: unknown } | null>(null);
  codigoLeido = signal('');
  /** Código sin ficha: se ofrece recibirlo como material nuevo. */
  sinFicha = signal<string | null>(null);
  esMaterial = computed(() => esMaterial(this.resultado()?.tipo));

  constructor(private api: ApiService, private router: Router, private route: ActivatedRoute) {}

  /** /scanner?codigo=X busca directamente (lo usa el código manual del panel). */
  ngAfterViewInit() {
    const codigo = this.route.snapshot.queryParamMap.get('codigo');
    // Fuera del ciclo de detección en curso: buscar cambia señales que la plantilla ya ha leído.
    if (codigo) queueMicrotask(() => this.buscar(codigo));
  }

  buscar(codigo: string) {
    if (!codigo) return;
    this.error.set('');
    this.resultado.set(null);
    this.sinFicha.set(null);
    this.codigoLeido.set(codigo);
    this.lector().codigo.set(codigo);

    this.api.escanear(codigo).subscribe({
      next: res => this.resultado.set(res),
      error: err => {
        if (err?.status === 404) {
          this.error.set(`No se encontró ningún elemento con código: ${codigo}`);
          this.sinFicha.set(codigo);
        } else {
          this.error.set(mensajeError(err, 'No se pudo buscar el código. Inténtalo de nuevo.'));
        }
      }
    });
  }

  irADetalle() {
    const r = this.resultado();
    if (!r) return;
    // El listado abre el formulario del elemento con ?editar=ID.
    this.router.navigate([RUTA_POR_TIPO[r.tipo] || '/'], { queryParams: { editar: r.id } });
  }

  vender() {
    const r = this.resultado();
    if (r) this.router.navigate(['/ventas'], { queryParams: { botellaId: r.id, nueva: 1 } });
  }

  programarTarea() {
    const r = this.resultado();
    if (r) this.router.navigate(['/tareas'], { queryParams: { nueva: 1, barricaId: r.id } });
  }

  embotellar() {
    const r = this.resultado();
    if (r) this.router.navigate(['/embotellar'], { queryParams: { vinoId: r.id } });
  }
}
