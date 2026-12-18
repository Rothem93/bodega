import { Injectable, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../auth/auth.service';
import { pasosVisibles, recorridoDeRuta, RECORRIDO_GENERAL, Recorrido } from './recorridos';

const CLAVE_VISTA = 'bodega.guia.vista';

/** Lanza los recorridos guiados (driver.js, cargado solo al usarlo) y recuerda si el usuario ya vio el general. */
@Injectable({ providedIn: 'root' })
export class GuiaService {
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);

  /** Hay un recorrido en marcha. */
  readonly activa = signal(false);

  /** El usuario aún no ha visto ni descartado el recorrido general. */
  pendiente(): boolean {
    return !this.vistos().includes(this.usuario());
  }

  descartar() {
    const vistos = this.vistos();
    if (!vistos.includes(this.usuario())) localStorage.setItem(CLAVE_VISTA, JSON.stringify([...vistos, this.usuario()]));
  }

  /** Recorrido de la pantalla actual (o el general si la pantalla no tiene uno propio). */
  deEstaPantalla(): Recorrido {
    return recorridoDeRuta(this.router.url);
  }

  async iniciar(recorrido: Recorrido = this.deEstaPantalla()) {
    if (this.activa()) return;
    const pasos = pasosVisibles(recorrido, this.auth.esAdmin(),
      clave => document.querySelector(`[data-guia="${clave}"]`), esVisible);
    if (!pasos.length) return;
    if (recorrido === RECORRIDO_GENERAL) this.descartar();

    // Al terminar el foco vuelve a donde estaba (el botón "Guía" normalmente).
    const origen = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    const { driver } = await import('driver.js');
    this.activa.set(true);
    const guia = driver({
      steps: pasos.map(p => ({
        element: p.elemento,
        popover: { title: p.titulo, description: p.texto },
      })),
      showProgress: pasos.length > 1,
      progressText: '{{current}} de {{total}}',
      nextBtnText: 'Siguiente',
      prevBtnText: 'Anterior',
      doneBtnText: 'Terminar',
      closeBtnLabel: 'Cerrar la guía',
      popoverClass: 'guia-popover',
      overlayClickBehavior: 'none',
      allowKeyboardControl: true,
      focus: 'popover',
      smoothScroll: !matchMedia('(prefers-reduced-motion: reduce)').matches,
      animate: !matchMedia('(prefers-reduced-motion: reduce)').matches,
      stagePadding: 6,
      stageRadius: 8,
      onPopoverRender: popover => {
        // Diálogo con nombre y descripción, y un título que los lectores de pantalla encuentran como encabezado.
        popover.title.id = 'guia-titulo';
        popover.description.id = 'guia-texto';
        popover.title.setAttribute('role', 'heading');
        popover.title.setAttribute('aria-level', '2');
        popover.wrapper.setAttribute('role', 'dialog');
        popover.wrapper.setAttribute('aria-labelledby', 'guia-titulo');
        popover.wrapper.setAttribute('aria-describedby', 'guia-texto');
      },
      onDestroyed: () => {
        this.activa.set(false);
        // Si el control desde el que se abrió ya no está (la tarjeta de bienvenida), el foco va al botón "Guía".
        const destino = origen?.isConnected ? origen
          : Array.from(document.querySelectorAll<HTMLElement>('[data-guia^="boton-guia"]')).find(esVisible);
        destino?.focus();
      },
    });
    guia.drive();
  }

  private usuario(): string {
    return this.auth.usuario()?.username ?? '';
  }

  private vistos(): string[] {
    try {
      const valor = JSON.parse(localStorage.getItem(CLAVE_VISTA) ?? '[]');
      return Array.isArray(valor) ? valor : [];
    } catch {
      return [];
    }
  }
}

function esVisible(el: Element): boolean {
  // checkVisibility no existe en navegadores antiguos (Safari < 17.4): se mira si ocupa sitio en pantalla.
  const comprobar = (el as Partial<Pick<Element, 'checkVisibility'>>).checkVisibility;
  return comprobar ? comprobar.call(el) : el.getClientRects().length > 0;
}
