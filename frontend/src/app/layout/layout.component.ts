import { Component, OnInit, signal } from '@angular/core';
import { RouterOutlet, RouterLink, RouterLinkActive, Router } from '@angular/router';
import { AuthService } from '../auth/auth.service';
import { SiAdminDirective } from '../auth/si-admin.directive';

@Component({
  selector: 'app-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, SiAdminDirective],
  template: `
    <nav class="navbar">
      <div class="nav-brand">Bodega</div>
      <button class="nav-toggle" (click)="menuOpen.set(!menuOpen())">
        @if (menuOpen()) { ✕ } @else { ☰ }
      </button>
      <div class="nav-links" [class.open]="menuOpen()">
        <a routerLink="/panel" routerLinkActive="active" (click)="menuOpen.set(false)">Inicio</a>
        <a routerLink="/scanner" routerLinkActive="active" (click)="menuOpen.set(false)">Scanner</a>
        <a routerLink="/embotellar" routerLinkActive="active" (click)="menuOpen.set(false)">Embotellar</a>
        <a routerLink="/ventas" routerLinkActive="active" (click)="menuOpen.set(false)">Ventas</a>
        <a routerLink="/tareas" routerLinkActive="active" (click)="menuOpen.set(false)">Tareas</a>
        <a routerLink="/movimientos" routerLinkActive="active" (click)="menuOpen.set(false)">Movimientos</a>
        <a routerLink="/barricas" routerLinkActive="active" (click)="menuOpen.set(false)">Barricas</a>
        <a routerLink="/botellas" routerLinkActive="active" (click)="menuOpen.set(false)">Botellas</a>
        <a routerLink="/vinos" routerLinkActive="active" (click)="menuOpen.set(false)">Vinos</a>
        <a routerLink="/corchos" routerLinkActive="active" (click)="menuOpen.set(false)">Corchos</a>
        <a routerLink="/canulas" routerLinkActive="active" (click)="menuOpen.set(false)">Cánulas</a>
        <a routerLink="/etiquetas" routerLinkActive="active" (click)="menuOpen.set(false)">Etiquetas</a>
        <a routerLink="/lotes" routerLinkActive="active" (click)="menuOpen.set(false)">Lotes</a>
        <a routerLink="/materiales-auxiliares" routerLinkActive="active" (click)="menuOpen.set(false)">Auxiliares</a>
        <a routerLink="/productos-enologicos" routerLinkActive="active" (click)="menuOpen.set(false)">Enológicos</a>
        <a routerLink="/catalogo" routerLinkActive="active" (click)="menuOpen.set(false)">Catálogo</a>
        <a *siAdmin routerLink="/usuarios" routerLinkActive="active" (click)="menuOpen.set(false)">Usuarios</a>
        <a routerLink="/cuenta" routerLinkActive="active" (click)="menuOpen.set(false)" class="nav-cuenta"
           [title]="'Mi cuenta (' + (auth.esAdmin() ? 'administrador' : 'operario') + ')'">{{ auth.usuario()?.username ?? 'Mi cuenta' }}</a>
        <a class="nav-logout-mobile" (click)="logout()">Salir</a>
      </div>
      <button class="btn btn-secondary btn-sm nav-logout-desktop" (click)="logout()">Salir</button>
    </nav>
    <div class="container">
      <router-outlet />
    </div>
  `,
  styles: [`
    .navbar {
      display: flex;
      align-items: center;
      background: #6b2fa0;
      color: white;
      padding: 0 20px;
      height: 52px;
      gap: 16px;
      position: relative;
    }
    .nav-brand { font-weight: 700; font-size: 18px; }
    .nav-toggle {
      display: none;
      background: none; border: none; color: white;
      font-size: 22px; cursor: pointer; margin-left: auto;
      padding: 4px 8px;
    }
    /* Con muchas secciones no caben en pantallas medianas: scroll propio en vez de ensanchar la página. */
    .nav-links { flex: 1; display: flex; gap: 4px; min-width: 0; overflow-x: auto; scrollbar-width: thin; }
    .nav-links a {
      color: rgba(255,255,255,0.8);
      text-decoration: none;
      padding: 6px 12px;
      border-radius: 4px;
      font-size: 14px;
      transition: background 0.2s;
      cursor: pointer;
      white-space: nowrap;
    }
    .nav-links a:hover { background: rgba(255,255,255,0.15); color: white; }
    .nav-links a.active { background: rgba(255,255,255,0.25); color: white; font-weight: 600; }
    .nav-logout-mobile { display: none; }
    .nav-logout-desktop { flex-shrink: 0; }

    @media (max-width: 768px) {
      .nav-toggle { display: block; }
      .nav-logout-desktop { display: none; }
      .nav-links {
        display: none;
        position: absolute;
        top: 52px; left: 0; right: 0;
        background: #6b2fa0;
        flex-direction: column;
        padding: 8px 12px 12px;
        gap: 2px;
        z-index: 999;
        box-shadow: 0 4px 12px rgba(0,0,0,0.3);
        overflow-x: visible;
      }
      .nav-links.open { display: flex; }
      .nav-links a { padding: 10px 16px; font-size: 15px; border-radius: 6px; }
      .nav-logout-mobile {
        display: block;
        margin-top: 8px;
        border-top: 1px solid rgba(255,255,255,0.2);
        padding-top: 12px !important;
        color: rgba(255,255,255,0.7) !important;
      }
    }
  `]
})
export class LayoutComponent implements OnInit {
  menuOpen = signal(false);

  constructor(readonly auth: AuthService, private router: Router) {}

  /** Rol al día: sesiones abiertas antes de existir los roles, o un cambio de rol hecho por un administrador. */
  ngOnInit() { this.auth.refrescarUsuario(); }

  logout() {
    this.menuOpen.set(false);
    this.auth.logout();
    this.router.navigate(['/login']);
  }
}
