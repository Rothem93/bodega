import { Component, OnDestroy, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { ApiService } from '../shared/api.service';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { RUTA_POR_TIPO } from '../shared/rutas';
import { Capacitor } from '@capacitor/core';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

declare const Html5Qrcode: any;

@Component({
  selector: 'app-scanner',
  standalone: true,
  imports: [CampoValidadoDirective, FormsModule, CommonModule, RouterLink],
  template: `
    <div class="card">
      <h2>Escanear Código de Barras</h2>
      <p style="color: #666; margin: 8px 0 16px">Escanea un código de barras con la cámara o ingresa el código manualmente.</p>

      <div class="actions">
        @if (!scanning()) {
          <button class="btn btn-primary" data-guia="scanner-camara" (click)="startScanner()">Abrir Cámara</button>
        } @else {
          <button class="btn btn-danger" (click)="stopScanner()">Cerrar Cámara</button>
        }
      </div>

      @if (scanning()) {
        <div class="scanner-region">
          <div id="scanner-reader" style="width: 100%"></div>
        </div>
      }

      <!-- Formulario con botón de envío: Enter envía, también con teclados IME y lectores que mandan Enter. -->
      <form ngNativeValidate role="search" aria-label="Buscar por código manual" class="form-group" data-guia="scanner-manual" style="margin-top: 16px"
            (ngSubmit)="buscar(manualCode)">
        <label for="scanner-manualCode">Código manual</label>
        <div style="display: flex; gap: 8px">
          <input id="scanner-manualCode" type="text" [(ngModel)]="manualCode" name="manualCode" placeholder="Ingresa el código de barras..."
                 autocomplete="off" autocapitalize="none" spellcheck="false" enterkeyhint="search">
          <button type="submit" class="btn btn-primary" [disabled]="!manualCode">Buscar</button>
        </div>
      </form>

      @if (error()) {
        <div class="alert alert-error" role="alert" style="margin-top: 16px">{{ error() }}</div>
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
              @switch (resultado()!.tipo) {
                @case ('botella') {
                  <button class="btn btn-success btn-sm" (click)="vender()">Vender</button>
                  <a class="btn btn-secondary btn-sm" routerLink="/trazabilidad" [queryParams]="{ botellaId: resultado()!.id }">Trazabilidad</a>
                }
                @case ('barrica') {
                  <button class="btn btn-success btn-sm" (click)="programarTarea()">Programar tarea</button>
                  <a class="btn btn-secondary btn-sm" routerLink="/operaciones" [queryParams]="{ origen: resultado()!.id }">Trasegar</a>
                  <a class="btn btn-secondary btn-sm" routerLink="/operaciones" [queryParams]="{ accion: 'relleno', destino: resultado()!.id }">Rellenar</a>
                  <a class="btn btn-secondary btn-sm" routerLink="/operaciones" [queryParams]="{ accion: 'merma', origen: resultado()!.id }">Merma</a>
                  <a class="btn btn-secondary btn-sm" routerLink="/analisis" [queryParams]="{ nueva: 1, barricaId: resultado()!.id }">Análisis</a>
                  <a class="btn btn-secondary btn-sm" routerLink="/trazabilidad" [queryParams]="{ barricaId: resultado()!.id }">Historial</a>
                }
                @case ('vino') {
                  <button class="btn btn-success btn-sm" (click)="embotellar()">Embotellar</button>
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
    this.error.set('');
    // En la app híbrida, el escáner nativo de ML Kit: más rápido y fiable con códigos de barras que la cámara web.
    if (Capacitor.isNativePlatform()) {
      await this.escanearNativo();
      return;
    }
    this.scanning.set(true);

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

  /**
   * Abre la pantalla de escaneo del sistema (Google Code Scanner en Android, sin permiso de cámara). En Android el
   * módulo de Google se descarga la primera vez: mientras tanto se avisa y se puede usar el código manual.
   */
  private async escanearNativo() {
    const { BarcodeScanner } = await import('@capacitor-mlkit/barcode-scanning');
    try {
      if (Capacitor.getPlatform() === 'android') {
        const { available } = await BarcodeScanner.isGoogleBarcodeScannerModuleAvailable();
        if (!available) {
          await BarcodeScanner.installGoogleBarcodeScannerModule();
          this.error.set('Se está descargando el escáner de Google. Vuelve a intentarlo en unos segundos.');
          return;
        }
      }
      const { barcodes } = await BarcodeScanner.scan();
      const codigo = barcodes[0]?.rawValue;
      if (codigo) this.buscar(codigo);
    } catch (err: any) {
      // Cerrar el escáner sin leer nada no es un error.
      if (!/cancel/i.test(err?.message ?? '')) {
        this.error.set('No se pudo abrir el escáner. Usa el modo manual.');
      }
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
