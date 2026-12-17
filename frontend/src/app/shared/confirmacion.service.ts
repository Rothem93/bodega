import { Injectable, signal } from '@angular/core';

export interface PeticionConfirmacion {
  mensaje: string;
  /** Texto del botón de aceptar. */
  aceptar: string;
  /** Acción destructiva: botón de aceptar en rojo. */
  peligro: boolean;
  /** Aviso con un solo botón. */
  soloAviso: boolean;
  responder: (ok: boolean) => void;
}

/**
 * Sustituye a {@code confirm()} y {@code alert()}: {@link ConfirmacionComponent}, en la raíz de la app, muestra la
 * petición en un {@code <dialog>} modal. Una cada vez: una petición nueva responde "no" a la anterior.
 */
@Injectable({ providedIn: 'root' })
export class ConfirmacionService {
  readonly peticion = signal<PeticionConfirmacion | null>(null);

  pedir(mensaje: string, opciones: { aceptar?: string; peligro?: boolean } = {}): Promise<boolean> {
    return this.abrir(mensaje, opciones.aceptar ?? 'Aceptar', opciones.peligro ?? false, false);
  }

  avisar(mensaje: string): Promise<void> {
    return this.abrir(mensaje, 'Aceptar', false, true).then(() => undefined);
  }

  private abrir(mensaje: string, aceptar: string, peligro: boolean, soloAviso: boolean): Promise<boolean> {
    this.peticion()?.responder(false);
    return new Promise(resolve => {
      let respondida = false;
      const peticion: PeticionConfirmacion = {
        mensaje, aceptar, peligro, soloAviso,
        responder: ok => {
          if (respondida) return;
          respondida = true;
          if (this.peticion() === peticion) this.peticion.set(null);
          resolve(ok);
        },
      };
      this.peticion.set(peticion);
    });
  }
}
