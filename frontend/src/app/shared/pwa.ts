import { EnvironmentProviders, inject, isDevMode, makeEnvironmentProviders, provideAppInitializer } from '@angular/core';
import { provideServiceWorker, SwUpdate } from '@angular/service-worker';
import { Capacitor } from '@capacitor/core';
import { filter } from 'rxjs';
import { ConfirmacionService } from './confirmacion.service';

/**
 * Service worker de la PWA: solo en el build de producción de la web. En `ng serve` no hay `ngsw-worker.js`, y dentro
 * de la app Capacitor los ficheros ya van en el APK (el build `movil` no genera el worker).
 */
export function swActivo(): boolean {
  return !isDevMode() && !Capacitor.isNativePlatform();
}

/**
 * Registra el service worker y avisa cuando hay una versión nueva desplegada. El worker solo guarda la aplicación
 * (HTML, JS, CSS, iconos), nunca las respuestas de /api: el stock y las sesiones se leen siempre del servidor.
 */
export function providePwa(): EnvironmentProviders {
  return makeEnvironmentProviders([
    provideServiceWorker('ngsw-worker.js', {
      enabled: swActivo(),
      // Registrar cuando la app esté estable (o a los 30 s) para no competir con la carga inicial.
      registrationStrategy: 'registerWhenStable:30000'
    }),
    provideAppInitializer(() => {
      const confirmacion = inject(ConfirmacionService);
      avisarActualizaciones(inject(SwUpdate), mensaje => confirmacion.pedir(mensaje, { aceptar: 'Recargar' }));
    })
  ]);
}

export function avisarActualizaciones(
  updates: SwUpdate,
  confirmar: (mensaje: string) => Promise<boolean>,
  recargar = () => document.location.reload()
): void {
  if (!updates.isEnabled) return;
  updates.versionUpdates
    .pipe(filter(evento => evento.type === 'VERSION_READY'))
    .subscribe(async () => {
      if (await confirmar('Hay una versión nueva de Bodega. ¿Recargar ahora?')) recargar();
    });
  // Caché del worker inservible (p. ej. ficheros borrados del servidor): solo se arregla recargando.
  updates.unrecoverable.subscribe(() => recargar());
}
