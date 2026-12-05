import { Component, OnDestroy, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { ApiService } from '../shared/api.service';
import { ActivatedRoute, Router } from '@angular/router';
import { RUTA_POR_TIPO } from '../shared/rutas';

declare const Html5Qrcode: any;

@Component({
  selector: 'app-scanner',
  standalone: true,
  imports: [FormsModule, CommonModule],
  template: `
    <div class="card">
      <h2>Escanear Código de Barras</h2>
      <p style="color: #666; margin: 8px 0 16px">Escanea un código de barras con la cámara o ingresa el código manualmente.</p>

      <div class="actions">
        @if (!scanning()) {
          <button class="btn btn-primary" (click)="startScanner()">Abrir Cámara</button>
        } @else {
          <button class="btn btn-danger" (click)="stopScanner()">Cerrar Cámara</button>
        }
      </div>

      @if (scanning()) {
        <div class="scanner-region">
          <div id="scanner-reader" style="width: 100%"></div>
        </div>
      }

      <div class="form-group" style="margin-top: 16px">
        <label>Código manual</label>
        <div style="display: flex; gap: 8px">
          <input type="text" [(ngModel)]="manualCode" placeholder="Ingresa el código de barras..."
                 (keyup.enter)="buscar(manualCode)">
          <button class="btn btn-primary" (click)="buscar(manualCode)" [disabled]="!manualCode">Buscar</button>
        </div>
      </div>

      @if (error()) {
        <div class="alert alert-error" style="margin-top: 16px">{{ error() }}</div>
      }

      @if (resultado()) {
        <div class="card" style="margin-top: 16px; border-left: 4px solid #6b2fa0">
          <div style="display: flex; justify-content: space-between; align-items: center">
            <div>
              <span class="badge badge-{{ resultado()!.tipo }}">{{ resultado()!.tipo | uppercase }}</span>
              <strong style="margin-left: 8px; font-size: 18px">{{ resultado()!.nombre }}</strong>
            </div>
            <div style="display:flex; gap:8px">
              <!-- Acción habitual según lo escaneado, además de abrir su ficha. -->
              @switch (resultado()!.tipo) {
                @case ('botella') { <button class="btn btn-success btn-sm" (click)="vender()">Vender</button> }
                @case ('barrica') { <button class="btn btn-success btn-sm" (click)="programarTarea()">Programar tarea</button> }
                @case ('vino') { <button class="btn btn-success btn-sm" (click)="embotellar()">Embotellar</button> }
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
export class ScannerComponent implements OnInit, OnDestroy {
  scanning = signal(false);
  manualCode = '';
  error = signal('');
  resultado = signal<{ tipo: string; id: number; nombre: string; detalle: unknown } | null>(null);
  private html5Qrcode: any = null;

  constructor(private api: ApiService, private router: Router, private route: ActivatedRoute) {}

  /** /scanner?codigo=X busca directamente (lo usa el código manual del panel). */
  ngOnInit() {
    const codigo = this.route.snapshot.queryParamMap.get('codigo');
    if (codigo) this.buscar(codigo);
  }

  async startScanner() {
    this.scanning.set(true);
    this.error.set('');

    await new Promise(r => setTimeout(r, 100));

    try {
      const { Html5Qrcode } = await import('html5-qrcode');
      this.html5Qrcode = new Html5Qrcode('scanner-reader');
      await this.html5Qrcode.start(
        { facingMode: 'environment' },
        { fps: 10, qrbox: { width: 300, height: 150 } },
        (decodedText: string) => {
          this.buscar(decodedText);
          this.stopScanner();
        },
        () => {}
      );
    } catch (err) {
      this.error.set('No se pudo acceder a la cámara. Usa el modo manual.');
      this.scanning.set(false);
    }
  }

  async stopScanner() {
    if (this.html5Qrcode) {
      try {
        await this.html5Qrcode.stop();
      } catch {
        // ignore
      }
      this.html5Qrcode = null;
    }
    this.scanning.set(false);
  }

  buscar(codigo: string) {
    if (!codigo) return;
    this.error.set('');
    this.resultado.set(null);
    this.manualCode = codigo;

    this.api.escanear(codigo).subscribe({
      next: res => this.resultado.set(res),
      error: () => this.error.set(`No se encontró ningún elemento con código: ${codigo}`)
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

  ngOnDestroy() {
    this.stopScanner();
  }
}
