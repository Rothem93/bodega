import { Injectable, signal, computed } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { tap } from 'rxjs';
import { environment } from '../../environments/environment';

const API = `${environment.apiUrl}/auth`;
const TOKEN_KEY = 'bodega_token';
const USUARIO_KEY = 'bodega_usuario';

export type Rol = 'ADMIN' | 'OPERARIO';
export interface UsuarioSesion { username: string; nombre: string | null; rol: Rol; }

function usuarioGuardado(): UsuarioSesion | null {
  try { return JSON.parse(localStorage.getItem(USUARIO_KEY) ?? 'null'); } catch { return null; }
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private tokenSignal = signal<string | null>(localStorage.getItem(TOKEN_KEY));
  readonly usuario = signal<UsuarioSesion | null>(usuarioGuardado());
  isLoggedIn = computed(() => !!this.tokenSignal());
  /** Solo para mostrar u ocultar acciones: los permisos los impone el backend (403). */
  esAdmin = computed(() => this.usuario()?.rol === 'ADMIN');

  constructor(private http: HttpClient) {}

  get token(): string | null {
    return this.tokenSignal();
  }

  login(username: string, password: string) {
    return this.http.post<UsuarioSesion & { token: string }>(`${API}/login`, { username, password }).pipe(
      tap(({ token, ...usuario }) => {
        localStorage.setItem(TOKEN_KEY, token);
        this.tokenSignal.set(token);
        this.guardarUsuario(usuario);
      })
    );
  }

  /** Actualiza rol y nombre (sesiones abiertas antes de los roles, o un cambio de rol hecho por un administrador). */
  refrescarUsuario() {
    if (!this.token) return;
    this.http.get<UsuarioSesion>(`${API}/yo`).subscribe({ next: u => this.guardarUsuario(u), error: () => {} });
  }

  cambiarPassword(actual: string, nueva: string) {
    return this.http.post<void>(`${API}/cambiar-password`, { actual, nueva });
  }

  logout() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USUARIO_KEY);
    this.tokenSignal.set(null);
    this.usuario.set(null);
  }

  private guardarUsuario({ username, nombre, rol }: UsuarioSesion) {
    const usuario = { username, nombre, rol };
    localStorage.setItem(USUARIO_KEY, JSON.stringify(usuario));
    this.usuario.set(usuario);
  }
}
