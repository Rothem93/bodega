import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from './auth.service';
import { mensajeError } from '../shared/api.service';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CampoValidadoDirective, FormsModule],
  template: `
    <div class="login-page">
      <div class="login-card">
        <h1>Bodega</h1>
        <p class="subtitle">Gestión de Bodega</p>

        @if (aviso) {
          <div class="alert alert-info" role="status">{{ aviso }}</div>
        }
        @if (error) {
          <div class="alert alert-error" role="alert">{{ error }}</div>
        }

        <form ngNativeValidate (ngSubmit)="login()">
          <div class="form-group">
            <label for="login-username">Usuario</label>
            <input id="login-username" type="text" [(ngModel)]="username" name="username" required autofocus
                   autocomplete="username" autocapitalize="none" spellcheck="false" enterkeyhint="next">
          </div>
          <div class="form-group">
            <label for="login-password">Contraseña</label>
            <div class="password">
              <input id="login-password" [type]="verPassword ? 'text' : 'password'" [(ngModel)]="password" name="password"
                     required autocomplete="current-password" enterkeyhint="go">
              <button type="button" class="ver-password" [attr.aria-pressed]="verPassword" aria-controls="login-password"
                      (click)="verPassword = !verPassword">{{ verPassword ? 'Ocultar' : 'Mostrar' }}</button>
            </div>
          </div>
          <button type="submit" class="btn btn-primary" style="width: 100%; margin-top: 8px" [disabled]="loading">
            {{ loading ? 'Entrando...' : 'Entrar' }}
          </button>
        </form>
      </div>
    </div>
  `,
  styles: [`
    .login-page {
      min-height: 100vh;
      min-height: 100dvh;
      padding: 16px;
      display: flex;
      align-items: center;
      justify-content: center;
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    }
    .login-card {
      background: white;
      padding: 40px;
      border-radius: 12px;
      box-shadow: 0 10px 40px rgba(0,0,0,0.2);
      width: min(360px, 90vw);
    }
    h1 { text-align: center; color: #6b2fa0; margin-bottom: 4px; }
    .subtitle { text-align: center; color: #999; margin-bottom: 24px; }
    .password { display: flex; gap: 6px; }
    .ver-password {
      flex-shrink: 0; padding: 0 10px; border: 1px solid #ddd; border-radius: 4px;
      background: white; color: #555; font-size: 13px; cursor: pointer;
    }
  `]
})
export class LoginComponent {
  username = '';
  password = '';
  error = '';
  loading = false;
  /** Mostrar la contraseña en claro (botón junto al campo). */
  verPassword = false;

  /** Por qué se ha vuelto al login: sesión caducada (interceptor) o contraseña cambiada (Mi cuenta). */
  aviso = '';
  constructor(private auth: AuthService, private router: Router, route: ActivatedRoute) {
    const params = route.snapshot.queryParamMap;
    if (params.get('caducada')) this.aviso = 'Tu sesión ha caducado o ya no es válida: vuelve a entrar.';
    if (params.get('password')) this.aviso = 'Contraseña cambiada: entra con la nueva.';
  }

  login() {
    this.loading = true;
    this.error = '';
    this.auth.login(this.username, this.password).subscribe({
      next: () => this.router.navigate(['/']),
      // Antes todo error era "Credenciales inválidas", también un servidor caído o el permiso de red local denegado.
      error: (err: HttpErrorResponse) => {
        this.aviso = '';
        this.error = err.status === 401 ? 'Credenciales inválidas'
          : err.status === 0 ? 'No se puede conectar con el servidor. Comprueba la conexión y, en Android, el permiso de red local (Ajustes de la app > Permisos > Dispositivos cercanos).'
          : mensajeError(err, 'No se pudo iniciar sesión');
        this.loading = false;
      }
    });
  }
}
