import { Component, OnDestroy, booleanAttribute, input, model, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Capacitor } from '@capacitor/core';
import { CampoValidadoDirective } from './campo-validado.directive';

/**
 * Lectura de un código de barras con la cámara (o el escáner nativo en la app) o escrito a mano. {@code prefijo}
 * distingue los ids y las claves `data-guia` de cada pantalla que lo usa.
 */
@Component({
  selector: 'app-lector-codigo',
  standalone: true,
  imports: [CampoValidadoDirective, FormsModule],
  template: `
    <div class="actions">
      @if (!scanning()) {
        <button type="button" class="btn btn-primary" [attr.data-guia]="prefijo() + '-camara'" (click)="startScanner()">{{ soloCamara() ? '📷 Escanear código' : 'Abrir Cámara' }}</button>
      } @else {
        <button type="button" class="btn btn-danger" (click)="stopScanner()">Cerrar Cámara</button>
      }
    </div>

    @if (scanning()) {
      <div class="scanner-region">
        <div [id]="prefijo() + '-reader'" style="width: 100%"></div>
      </div>
    }

    @if (!soloCamara()) {
      <!-- Formulario con botón de envío: Enter envía, también con teclados IME y lectores que mandan Enter. -->
      <form ngNativeValidate role="search" aria-label="Buscar por código manual" class="form-group" [attr.data-guia]="prefijo() + '-manual'" style="margin-top: 16px"
            (ngSubmit)="emitir(codigo())">
        <label [attr.for]="prefijo() + '-manualCode'">Código manual</label>
        <div style="display: flex; gap: 8px">
          <input [id]="prefijo() + '-manualCode'" type="text" [(ngModel)]="codigo" name="manualCode" placeholder="Ingresa el código de barras..."
                 autocomplete="off" autocapitalize="none" spellcheck="false" enterkeyhint="search">
          <button type="submit" class="btn btn-primary" [disabled]="!codigo().trim()">Buscar</button>
        </div>
      </form>
    }

    @if (error()) {
      <div class="alert alert-error" role="alert" style="margin-top: 16px">{{ error() }}</div>
    }
  `
})
export class LectorCodigoComponent implements OnDestroy {
  readonly prefijo = input.required<string>();
  /** Sin el código manual, para usarlo dentro del formulario de una ficha (no se pueden anidar formularios). */
  readonly soloCamara = input(false, { transform: booleanAttribute });
  /** Texto del código manual; tras una lectura, el código leído. */
  readonly codigo = model('');
  readonly leido = output<string>();
  readonly scanning = signal(false);
  readonly error = signal('');
  private html5Qrcode: any = null;

  emitir(codigo: string) {
    const limpio = codigo.trim();
    if (!limpio) return;
    this.error.set('');
    this.codigo.set(limpio);
    this.leido.emit(limpio);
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
      this.html5Qrcode = new Html5Qrcode(`${this.prefijo()}-reader`);
      await this.html5Qrcode.start(
        { facingMode: 'environment' },
        { fps: 10, qrbox: { width: 300, height: 150 } },
        (decodedText: string) => {
          // Puede leer el mismo código varias veces antes de que la cámara termine de cerrarse.
          if (!this.html5Qrcode) return;
          this.stopScanner();
          this.emitir(decodedText);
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
      if (codigo) this.emitir(codigo);
    } catch (err: any) {
      // Cerrar el escáner sin leer nada no es un error.
      if (!/cancel/i.test(err?.message ?? '')) {
        this.error.set('No se pudo abrir el escáner. Usa el modo manual.');
      }
    }
  }

  async stopScanner() {
    const camara = this.html5Qrcode;
    this.html5Qrcode = null;
    if (camara) {
      try {
        // El contenedor sigue en la plantilla (scanning) hasta que termina: html5-qrcode lo necesita para cerrar.
        await camara.stop();
      } catch {
        // Ya estaba cerrada.
      }
    }
    this.scanning.set(false);
  }

  ngOnDestroy() {
    this.stopScanner();
  }
}
