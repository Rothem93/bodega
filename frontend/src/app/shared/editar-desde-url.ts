import { inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ApiService } from './api.service';
import { ConfirmacionService } from './confirmacion.service';

/**
 * Ficha de un elemento desde fuera del listado: si la URL trae {@code ?editar=ID}, carga ese elemento de
 * {@code /api/<recurso>/ID} y se lo pasa a {@code abrir} (el formulario de edición). Después quita el parámetro
 * para que recargar la página no lo vuelva a abrir. Lo usan el escáner y el panel.
 *
 * Llamar desde el constructor del componente (necesita contexto de inyección).
 */
export function editarDesdeUrl<T>(recurso: string, abrir: (elemento: T) => void): void {
  const route = inject(ActivatedRoute);
  const router = inject(Router);
  const api = inject(ApiService);
  const confirmacion = inject(ConfirmacionService);
  const id = Number(route.snapshot.queryParamMap.get('editar'));
  if (!id) return;
  api.get<T>(`${recurso}/${id}`).subscribe({
    next: elemento => {
      abrir(elemento);
      router.navigate([], { queryParams: { editar: null }, queryParamsHandling: 'merge', replaceUrl: true });
    },
    error: () => confirmacion.avisar(`No se encontró el elemento #${id}.`)
  });
}
