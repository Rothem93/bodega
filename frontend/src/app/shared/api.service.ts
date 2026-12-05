import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

const BASE = environment.apiUrl;

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  constructor(private http: HttpClient) {}

  getPage<T>(path: string, page = 0, size = 20): Observable<Page<T>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Page<T>>(`${BASE}/${path}`, { params });
  }

  get<T>(path: string): Observable<T> {
    return this.http.get<T>(`${BASE}/${path}`);
  }

  post<T>(path: string, body: unknown): Observable<T> {
    return this.http.post<T>(`${BASE}/${path}`, body);
  }

  put<T>(path: string, body: unknown): Observable<T> {
    return this.http.put<T>(`${BASE}/${path}`, body);
  }

  delete(path: string): Observable<void> {
    return this.http.delete<void>(`${BASE}/${path}`);
  }

  escanear(codigo: string): Observable<{ tipo: string; id: number; nombre: string; detalle: unknown }> {
    return this.http.get<{ tipo: string; id: number; nombre: string; detalle: unknown }>(`${BASE}/escaneo/${encodeURIComponent(codigo)}`);
  }
}
