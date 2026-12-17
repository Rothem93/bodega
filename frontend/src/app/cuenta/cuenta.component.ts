import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../auth/auth.service';
import { mensajeError } from '../shared/api.service';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

/** Mi cuenta: quién soy y cambio de contraseña (cierra la sesión: el token anterior deja de valer). */
@Component({
  selector: 'app-cuenta',
  standalone: true,
  imports: [CampoValidadoDirective, FormsModule],
  template: `
    <div class="card" style="max-width:480px">
      <h2>Mi cuenta</h2>
      @if (auth.usuario(); as u) {
        <p><strong>{{ u.nombre ?? u.username }}</strong> · {{ u.username }} · {{ u.rol === 'ADMIN' ? 'Administrador' : 'Operario' }}</p>
      }
      <h3 style="margin-top:16px">Cambiar contraseña</h3>
      <form ngNativeValidate (ngSubmit)="cambiar()">
        <div class="form-group"><label for="cuenta-actual">Contraseña actual</label>
          <input id="cuenta-actual" type="password" [(ngModel)]="actual" name="actual" required autocomplete="current-password"></div>
        <div class="form-group"><label for="cuenta-nueva">Contraseña nueva</label>
          <input id="cuenta-nueva" type="password" [(ngModel)]="nueva" name="nueva" required minlength="8" autocomplete="new-password"></div>
        <div class="form-group"><label for="cuenta-repetida">Repite la nueva</label>
          <input id="cuenta-repetida" type="password" [(ngModel)]="repetida" name="repetida" required autocomplete="new-password">
          @if (repetida && repetida !== nueva) { <small style="color:#c62828">No coincide.</small> }
        </div>
        @if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }
        <button type="submit" class="btn btn-primary"
                [disabled]="guardando() || !actual || nueva.length < 8 || nueva !== repetida">Cambiar contraseña</button>
      </form>
    </div>
  `
})
export class CuentaComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  actual = '';
  nueva = '';
  repetida = '';
  error = signal<string | null>(null);
  guardando = signal(false);

  cambiar() {
    this.guardando.set(true);
    this.error.set(null);
    this.auth.cambiarPassword(this.actual, this.nueva).subscribe({
      next: () => {
        this.auth.logout();
        this.router.navigate(['/login'], { queryParams: { password: 1 } });
      },
      error: err => { this.guardando.set(false); this.error.set(mensajeError(err, 'No se pudo cambiar la contraseña')); }
    });
  }
}
