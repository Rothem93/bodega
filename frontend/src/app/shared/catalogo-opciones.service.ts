import { Injectable, Signal, WritableSignal, signal } from '@angular/core';
import { ApiService } from './api.service';

export interface Opcion { id: number; nombre: string; }

/**
 * Opciones de los catálogos de tipos para los desplegables, cargadas una vez por catálogo y compartidas entre
 * pantallas. La pantalla de catálogo llama a {@link refrescar} tras cada cambio.
 */
@Injectable({ providedIn: 'root' })
export class CatalogoOpcionesService {
  private readonly cache = new Map<string, WritableSignal<Opcion[]>>();

  constructor(private api: ApiService) {}

  /** {@code ruta}: tipos-uva, tipos-corcho… (la de /api/catalogo/{ruta}). */
  opciones(ruta: string): Signal<Opcion[]> {
    let opciones = this.cache.get(ruta);
    if (!opciones) {
      opciones = signal<Opcion[]>([]);
      this.cache.set(ruta, opciones);
      this.cargar(ruta);
    }
    return opciones.asReadonly();
  }

  nombre(ruta: string, id: number | null): string {
    if (id === null) return '-';
    return this.opciones(ruta)().find(o => o.id === id)?.nombre ?? `#${id}`;
  }

  refrescar(ruta: string) {
    if (this.cache.has(ruta)) this.cargar(ruta);
  }

  private cargar(ruta: string) {
    // Si falla, la lista queda vacía y se reintenta en la siguiente llamada.
    this.api.getPage<Opcion>(`catalogo/${ruta}`, 0, 500).subscribe({
      next: p => this.cache.get(ruta)!.set(p.content),
      error: () => this.cache.delete(ruta)
    });
  }
}
