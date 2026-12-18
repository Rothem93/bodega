import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { guardarFichero, nombreDeFichero } from './descarga';
import { environment } from '../../environments/environment';

const BASE = environment.apiUrl;

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export type Filtros = Record<string, string | number | null | undefined>;

function conFiltros(params: HttpParams, filtros: Filtros): HttpParams {
  for (const [clave, valor] of Object.entries(filtros)) {
    if (valor !== null && valor !== undefined && valor !== '') params = params.set(clave, valor);
  }
  return params;
}

/** Mensaje de un error del backend (ProblemDetail): detalle y, si es de validación, los campos. */
export function mensajeError(err: any, porDefecto = 'No se pudo completar la operación'): string {
  const problema = err?.error;
  const errores: string[] = Array.isArray(problema?.errores) ? problema.errores : [];  // ["cantidad: debe ser mayor que 0", …]
  return [problema?.detail, ...errores].filter(Boolean).join(' · ') || porDefecto;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  constructor(private http: HttpClient) {}

  /** {@code filtros}: parámetros extra de la consulta; los vacíos no se envían. */
  getPage<T>(path: string, page = 0, size = 20, filtros: Filtros = {}): Observable<Page<T>> {
    const params = conFiltros(new HttpParams().set('page', page).set('size', size), filtros);
    return this.http.get<Page<T>>(`${BASE}/${path}`, { params });
  }

  get<T>(path: string, filtros: Filtros = {}): Observable<T> {
    return this.http.get<T>(`${BASE}/${path}`, { params: conFiltros(new HttpParams(), filtros) });
  }

  /** Descarga un fichero (CSV de exportación…) y lo guarda con el nombre que da el servidor. */
  descargar(path: string, filtros: Filtros = {}, porDefecto = 'exportacion.csv'): Observable<void> {
    return this.http.get(`${BASE}/${path}`, { params: conFiltros(new HttpParams(), filtros), responseType: 'blob', observe: 'response' })
      .pipe(map(r => guardarFichero(r.body ?? new Blob(), nombreDeFichero(r.headers.get('Content-Disposition'), porDefecto))));
  }

  post<T>(path: string, body: unknown): Observable<T> {
    return this.http.post<T>(`${BASE}/${path}`, body);
  }

  /**
   * {@code version}: la que tenía la ficha al abrir el formulario. Va en la cabecera If-Match y el backend responde 409
   * si otra persona u operación la ha cambiado desde entonces, en lugar de pisar sus cambios.
   */
  put<T>(path: string, body: unknown, version?: number | null): Observable<T> {
    const headers = version != null ? new HttpHeaders({ 'If-Match': String(version) }) : undefined;
    return this.http.put<T>(`${BASE}/${path}`, body, { headers });
  }

  delete(path: string): Observable<void> {
    return this.http.delete<void>(`${BASE}/${path}`);
  }

  escanear(codigo: string): Observable<{ tipo: string; id: number; nombre: string; detalle: unknown }> {
    return this.http.get<{ tipo: string; id: number; nombre: string; detalle: unknown }>(`${BASE}/escaneo/${encodeURIComponent(codigo)}`);
  }
}
