import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { ApiService, mensajeError } from '../shared/api.service';
import { AuthService, Rol } from '../auth/auth.service';
import { FichaModalComponent } from '../shared/ficha-modal.component';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

interface Usuario { id: number; username: string; nombre: string | null; rol: Rol; activo: boolean; fechaAlta: string; }
type Modo = 'nuevo' | 'editar' | 'password';
interface UsuarioForm { username: string; nombre: string | null; rol: Rol; activo: boolean; password: string; }

const ROLES: { valor: Rol; nombre: string; descripcion: string }[] = [
  { valor: 'OPERARIO', nombre: 'Operario', descripcion: 'Solo recibe materiales: da entrada, da de alta los nuevos y asocia códigos. El resto lo consulta sin poder cambiarlo.' },
  { valor: 'ADMIN', nombre: 'Administrador', descripcion: 'Todo, incluidas fichas, catálogo, borrados y usuarios.' },
];

/** Gestión de usuarios (solo administradores). No se borran: se desactivan, y el historial conserva su nombre. */
@Component({
  selector: 'app-usuario-list',
  standalone: true,
  imports: [CampoValidadoDirective, FichaModalComponent, FormsModule, CommonModule],
  template: `
    <div class="card">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:16px">
        <h2>Usuarios</h2>
        <button class="btn btn-primary" (click)="abrir('nuevo')">+ Nuevo usuario</button>
      </div>
      @if (errorListado()) { <div class="alert alert-error" role="alert">{{ errorListado() }}</div> }
      <div class="table-responsive"><table>
        <thead><tr><th>Usuario</th><th>Nombre</th><th>Rol</th><th>Estado</th><th>Alta</th><th>Acciones</th></tr></thead>
        <tbody>
          @for (u of items(); track u.id) {
            <tr [style.opacity]="u.activo ? 1 : 0.55">
              <td><strong>{{ u.username }}</strong>@if (u.username === yo()) { <small style="color:#888"> (tú)</small> }</td>
              <td>{{ u.nombre ?? '-' }}</td>
              <td>{{ nombreRol(u.rol) }}</td>
              <td>{{ u.activo ? 'Activo' : 'Desactivado' }}</td>
              <td>{{ u.fechaAlta | date:'dd/MM/yyyy' }}</td>
              <td>
                <button class="btn btn-secondary btn-sm" (click)="abrir('editar', u)">Editar</button>
                <button class="btn btn-secondary btn-sm" (click)="abrir('password', u)" style="margin-left:4px">Contraseña</button>
              </td>
            </tr>
          }
        </tbody>
      </table></div>
    </div>

    @if (modo(); as m) {
      <app-ficha-modal (cerrar)="cerrar()">
        <h3>{{ m === 'nuevo' ? 'Nuevo usuario' : m === 'editar' ? 'Editar ' + form.username : 'Contraseña de ' + form.username }}</h3>
        <form ngNativeValidate (ngSubmit)="guardar()">
          @if (m === 'nuevo') {
            <div class="form-group"><label for="usuario-username">Usuario *</label>
              <input id="usuario-username" [(ngModel)]="form.username" name="username" required maxlength="50" autocomplete="off">
              <small style="color:#888">Letras sin tildes, números, punto, guion y guion bajo.</small>
            </div>
          }
          @if (m !== 'password') {
            <div class="form-group"><label for="usuario-nombre">Nombre</label><input id="usuario-nombre" [(ngModel)]="form.nombre" name="nombre" maxlength="100"></div>
            <div class="form-group"><label for="usuario-rol">Rol *</label>
              <select id="usuario-rol" [(ngModel)]="form.rol" name="rol">
                @for (r of roles; track r.valor) { <option [ngValue]="r.valor">{{ r.nombre }}</option> }
              </select>
              <small style="color:#888">{{ descripcionRol(form.rol) }}</small>
            </div>
          }
          @if (m === 'editar') {
            <div class="form-group">
              <label style="display:flex; gap:8px; align-items:center">
                <input type="checkbox" [(ngModel)]="form.activo" name="activo" style="width:auto"> Activo
              </label>
              @if (!form.activo) { <small style="color:#888">Un usuario desactivado no puede entrar y pierde la sesión al momento.</small> }
            </div>
          }
          @if (m !== 'editar') {
            <div class="form-group"><label for="usuario-password">{{ m === 'nuevo' ? 'Contraseña *' : 'Contraseña nueva *' }}</label>
              <input id="usuario-password" type="password" [(ngModel)]="form.password" name="password" required minlength="8" autocomplete="new-password">
              <small style="color:#888">Mínimo 8 caracteres.@if (m === 'password') { Sus sesiones abiertas se cerrarán. }</small>
            </div>
          }
          @if (errorForm()) { <div class="alert alert-error" role="alert">{{ errorForm() }}</div> }
          <div style="display:flex; gap:8px; margin-top:16px">
            <button type="submit" class="btn btn-primary" [disabled]="guardando()">Guardar</button>
            <button type="button" class="btn btn-secondary" (click)="cerrar()">Cancelar</button>
          </div>
        </form>
      </app-ficha-modal>
    }
  `
})
export class UsuarioListComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  readonly roles = ROLES;
  readonly yo = () => this.auth.usuario()?.username;

  items = signal<Usuario[]>([]);
  errorListado = signal<string | null>(null);
  modo = signal<Modo | null>(null);
  errorForm = signal<string | null>(null);
  guardando = signal(false);
  form: UsuarioForm = { username: '', nombre: null, rol: 'OPERARIO', activo: true, password: '' };
  private editId = 0;

  ngOnInit() { this.load(); }

  nombreRol(rol: Rol) { return ROLES.find(r => r.valor === rol)?.nombre ?? rol; }
  descripcionRol(rol: Rol) { return ROLES.find(r => r.valor === rol)?.descripcion ?? ''; }

  load() {
    this.api.get<Usuario[]>('usuarios').subscribe({
      next: u => this.items.set(u),
      error: err => this.errorListado.set(mensajeError(err, 'No se pudieron cargar los usuarios'))
    });
  }

  abrir(modo: Modo, u?: Usuario) {
    this.editId = u?.id ?? 0;
    this.form = u ? { username: u.username, nombre: u.nombre, rol: u.rol, activo: u.activo, password: '' }
                  : { username: '', nombre: null, rol: 'OPERARIO', activo: true, password: '' };
    this.errorForm.set(null);
    this.modo.set(modo);
  }

  cerrar() { this.modo.set(null); }

  guardar() {
    const f = this.form;
    const peticion = this.modo() === 'nuevo'
      ? this.api.post('usuarios', { username: f.username.trim(), nombre: f.nombre, rol: f.rol, password: f.password })
      : this.modo() === 'editar'
        ? this.api.put(`usuarios/${this.editId}`, { nombre: f.nombre, rol: f.rol, activo: f.activo })
        : this.api.post(`usuarios/${this.editId}/password`, { password: f.password });
    this.guardando.set(true);
    peticion.subscribe({
      next: () => { this.guardando.set(false); this.cerrar(); this.load(); },
      error: err => { this.guardando.set(false); this.errorForm.set(mensajeError(err, 'No se pudo guardar')); }
    });
  }
}
