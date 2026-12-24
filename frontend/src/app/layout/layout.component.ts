import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter, map } from 'rxjs';
import { AuthService } from '../auth/auth.service';
import { GRUPOS_MENU, gruposVisibles, tituloDeRuta } from './menu';
import { ModalDirective } from '../shared/modal.directive';
import { GuiaService } from '../shared/guia/guia.service';

@Component({
  selector: 'app-layout',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, ModalDirective],
  template: `
    <!-- Escritorio: barra lateral con las secciones agrupadas -->
    <aside class="sidebar" aria-label="Menú principal">
      <a routerLink="/panel" class="marca">Bodega</a>
      <nav class="sidebar-grupos" data-guia="menu-lateral">
        @for (grupo of grupos(); track grupo.titulo) {
          <div class="grupo">
            <div class="grupo-titulo">{{ grupo.titulo }}</div>
            @for (item of grupo.items; track item.ruta) {
              <a [routerLink]="item.ruta" routerLinkActive="activo" ariaCurrentWhenActive="page">{{ item.texto }}</a>
            }
          </div>
        }
      </nav>
      <button type="button" class="boton-guia" data-guia="boton-guia-lateral" (click)="guia.iniciar()">
        <span class="icono-guia" aria-hidden="true">?</span> Guía de esta pantalla
      </button>
      <div class="sidebar-pie">
        <a routerLink="/cuenta" routerLinkActive="activo" class="cuenta" [title]="tituloCuenta()" data-guia="cuenta-lateral">
          <span class="avatar">{{ inicial() }}</span>
          <span class="cuenta-texto">
            <span class="cuenta-nombre">{{ auth.usuario()?.username ?? 'Mi cuenta' }}</span>
            <span class="cuenta-rol">{{ auth.esAdmin() ? 'Administrador' : 'Operario' }}</span>
          </span>
        </a>
        <button type="button" class="salir" (click)="logout()">Salir</button>
      </div>
    </aside>

    <!-- Móvil: barra superior con el título de la pantalla -->
    <header class="topbar">
      <span class="topbar-titulo">{{ titulo() }}</span>
      <div class="topbar-acciones">
        <button type="button" class="guia-movil" data-guia="boton-guia-movil" (click)="guia.iniciar()"
                aria-label="Guía de esta pantalla" title="Guía de esta pantalla">?</button>
        <a routerLink="/cuenta" class="avatar" [title]="tituloCuenta()" aria-label="Mi cuenta" data-guia="cuenta-movil">{{ inicial() }}</a>
      </div>
    </header>

    <main class="contenido">
      <div class="container">
        <router-outlet />
      </div>
    </main>

    <!-- Móvil: accesos principales al alcance del pulgar -->
    <nav class="tabbar" aria-label="Accesos principales" data-guia="tabbar">
      <a routerLink="/panel" routerLinkActive="activo" ariaCurrentWhenActive="page" (click)="cerrarMas()">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z"/></svg>
        <span>Inicio</span>
      </a>
      <a routerLink="/tareas" routerLinkActive="activo" ariaCurrentWhenActive="page" (click)="cerrarMas()">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 5h11M9 12h11M9 19h11M4 5l1 1 2-2M4 12l1 1 2-2M4 19l1 1 2-2"/></svg>
        <span>Tareas</span>
      </a>
      <a routerLink="/scanner" routerLinkActive="activo" ariaCurrentWhenActive="page" class="escanear" data-guia="tab-escanear" (click)="cerrarMas()">
        <span class="escanear-boton">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3M7 12h10"/></svg>
        </span>
        <span>Escanear</span>
      </a>
      @if (auth.esAdmin()) {
        <a routerLink="/ventas" routerLinkActive="activo" ariaCurrentWhenActive="page" (click)="cerrarMas()">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 4h2l2.4 11.2a1 1 0 0 0 1 .8h8.9a1 1 0 0 0 1-.8L20 8H6M9 20h.01M17 20h.01"/></svg>
          <span>Ventas</span>
        </a>
      } @else {
        <a routerLink="/recepcion" routerLinkActive="activo" ariaCurrentWhenActive="page" (click)="cerrarMas()">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 3l8 4.5v9L12 21l-8-4.5v-9zM4 7.5l8 4.5 8-4.5M12 12v9"/></svg>
          <span>Recepción</span>
        </a>
      }
      <button type="button" [class.activo]="masAbierto()" (click)="masAbierto.set(!masAbierto())"
              [attr.aria-expanded]="masAbierto()" aria-controls="panel-mas" data-guia="tab-mas">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 6h16M4 12h16M4 18h16"/></svg>
        <span>Más</span>
      </button>
    </nav>

    <!-- Móvil: todas las secciones, agrupadas, en una hoja inferior modal (Esc, gesto atrás o pulsar fuera la cierran) -->
    @if (masAbierto()) {
      <dialog appModal id="panel-mas" class="panel-mas" closedby="any" aria-label="Todas las secciones" (close)="cerrarMas()">
        <div class="asa" aria-hidden="true"></div>
        @for (grupo of grupos(); track grupo.titulo) {
          <div class="grupo">
            <div class="grupo-titulo">{{ grupo.titulo }}</div>
            <div class="rejilla">
              @for (item of grupo.items; track item.ruta) {
                <a [routerLink]="item.ruta" routerLinkActive="activo" ariaCurrentWhenActive="page" (click)="cerrarMas()">{{ item.texto }}</a>
              }
            </div>
          </div>
        }
        <div class="panel-pie">
          <a routerLink="/cuenta" (click)="cerrarMas()">Mi cuenta · {{ auth.usuario()?.username }}</a>
          <button type="button" class="salir" (click)="logout()">Salir</button>
        </div>
      </dialog>
    }
  `,
  styles: [`
    :host { --morado: #6b2fa0; --ancho-lateral: 232px; --alto-tabbar: 64px; display: block; }

    /* ---------- Escritorio ---------- */
    .sidebar {
      position: fixed; inset: 0 auto 0 0; width: var(--ancho-lateral);
      display: flex; flex-direction: column;
      background: var(--morado); color: white; z-index: 50;
    }
    .marca { display: block; padding: 18px 20px 12px; font-size: 20px; font-weight: 700; color: white; text-decoration: none; }
    .sidebar-grupos { flex: 1; overflow-y: auto; padding: 0 10px 12px; scrollbar-width: thin; }
    .grupo { margin-top: 12px; }
    .grupo-titulo {
      padding: 0 10px 4px; font-size: 11px; font-weight: 600; letter-spacing: .06em;
      text-transform: uppercase; color: rgba(255,255,255,.6);
    }
    .sidebar-grupos a {
      display: block; padding: 7px 10px; border-radius: 6px;
      color: rgba(255,255,255,.88); text-decoration: none; font-size: 14px;
    }
    .sidebar-grupos a:hover { background: rgba(255,255,255,.12); color: white; }
    .sidebar-grupos a.activo { background: white; color: var(--morado); font-weight: 600; }
    .sidebar a:focus-visible, .sidebar button:focus-visible { outline: 2px solid white; outline-offset: 2px; }

    .sidebar-pie { display: flex; align-items: center; gap: 8px; padding: 12px; border-top: 1px solid rgba(255,255,255,.18); }
    .cuenta { flex: 1; min-width: 0; display: flex; align-items: center; gap: 10px; padding: 6px; border-radius: 6px; color: white; text-decoration: none; }
    .cuenta:hover, .cuenta.activo { background: rgba(255,255,255,.12); }
    .cuenta-texto { display: flex; flex-direction: column; min-width: 0; }
    .cuenta-nombre { font-size: 14px; font-weight: 600; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .cuenta-rol { font-size: 12px; color: rgba(255,255,255,.7); }
    .avatar {
      flex-shrink: 0; width: 32px; height: 32px; border-radius: 50%;
      display: inline-flex; align-items: center; justify-content: center;
      background: rgba(255,255,255,.2); color: white; font-weight: 700; font-size: 14px; text-decoration: none;
    }
    .salir {
      background: none; border: 1px solid rgba(255,255,255,.4); color: white;
      border-radius: 6px; padding: 6px 10px; font-size: 13px; cursor: pointer;
    }
    .salir:hover { background: rgba(255,255,255,.12); }
    .boton-guia {
      display: flex; align-items: center; gap: 8px; margin: 0 10px 8px; padding: 8px 10px;
      background: none; border: 1px solid rgba(255,255,255,.3); border-radius: 6px;
      color: white; font-size: 13px; text-align: left; cursor: pointer;
    }
    .boton-guia:hover { background: rgba(255,255,255,.12); }
    .icono-guia, .guia-movil {
      flex-shrink: 0; width: 22px; height: 22px; border-radius: 50%;
      display: inline-flex; align-items: center; justify-content: center;
      border: 1.5px solid currentColor; font-weight: 700; font-size: 13px; line-height: 1;
    }
    .guia-movil { width: 32px; height: 32px; font-size: 16px; background: none; color: white; border-color: rgba(255,255,255,.7); cursor: pointer; }
    .topbar-acciones { display: flex; align-items: center; gap: 10px; }

    .contenido { margin-left: var(--ancho-lateral); min-height: 100vh; }
    .topbar, .tabbar { display: none; }

    /* ---------- Móvil y tablet ---------- */
    @media (max-width: 899px) {
      .sidebar { display: none; }
      .contenido { margin-left: 0; padding-bottom: calc(var(--alto-tabbar) + env(safe-area-inset-bottom)); }

      .topbar {
        position: sticky; top: 0; z-index: 50;
        display: flex; align-items: center; justify-content: space-between;
        height: calc(52px + env(safe-area-inset-top)); padding: env(safe-area-inset-top) 16px 0;
        background: var(--morado); color: white;
      }
      .topbar-titulo { font-size: 18px; font-weight: 600; }

      .tabbar {
        position: fixed; left: 0; right: 0; bottom: 0; z-index: 60;
        display: grid; grid-template-columns: repeat(5, 1fr);
        height: calc(var(--alto-tabbar) + env(safe-area-inset-bottom)); padding-bottom: env(safe-area-inset-bottom);
        background: white; border-top: 1px solid #e3e3e3; box-shadow: 0 -2px 8px rgba(0,0,0,.06);
      }
      .tabbar a, .tabbar button {
        display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 3px;
        background: none; border: none; font: inherit; font-size: 11px;
        color: #666; text-decoration: none; cursor: pointer; -webkit-tap-highlight-color: transparent;
      }
      .tabbar svg { width: 24px; height: 24px; fill: none; stroke: currentColor; stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
      .tabbar .activo { color: var(--morado); font-weight: 600; }
      .tabbar a:focus-visible, .tabbar button:focus-visible { outline: 2px solid var(--morado); outline-offset: -4px; border-radius: 8px; }

      .escanear-boton {
        width: 52px; height: 52px; margin-top: -22px; border-radius: 50%;
        display: flex; align-items: center; justify-content: center;
        background: var(--morado); color: white; box-shadow: 0 4px 10px rgba(107,47,160,.4);
      }
      .escanear-boton svg { width: 28px; height: 28px; }
      .tabbar .escanear.activo .escanear-boton { box-shadow: 0 0 0 3px #e9dcf5, 0 4px 10px rgba(107,47,160,.4); }

      /* <dialog> en la capa superior, pegado abajo; el scroll de dentro no pasa a la página. */
      .panel-mas {
        inset: auto 0 0; margin: 0; width: 100%; max-width: none; border: none;
        max-height: 80vh; max-height: 80dvh; overflow-y: auto; overscroll-behavior: contain;
        padding: 8px 16px calc(env(safe-area-inset-bottom) + 16px); color: inherit;
        background: white; border-radius: 16px 16px 0 0; box-shadow: 0 -6px 24px rgba(0,0,0,.2);
        animation: subir .18s ease-out;
      }
      .panel-mas::backdrop { background: rgba(0,0,0,.35); overflow: hidden; overscroll-behavior: contain; }
      .asa { width: 40px; height: 4px; margin: 0 auto 4px; border-radius: 2px; background: #d6d6d6; }
      .panel-mas .grupo-titulo { color: #888; padding: 0 2px 6px; }
      .rejilla { display: grid; grid-template-columns: repeat(auto-fill, minmax(140px, 1fr)); gap: 8px; }
      .rejilla a {
        display: flex; align-items: center; min-height: 48px; padding: 10px 12px;
        border-radius: 10px; background: #f4f0f8; color: #333; text-decoration: none; font-size: 15px;
      }
      .rejilla a.activo { background: var(--morado); color: white; font-weight: 600; }
      .panel-pie {
        display: flex; align-items: center; justify-content: space-between; gap: 12px;
        margin-top: 16px; padding-top: 12px; border-top: 1px solid #eee;
      }
      .panel-pie a { color: var(--morado); text-decoration: none; font-weight: 600; }
      .panel-pie .salir { color: #c62828; border-color: #c62828; }
    }
    @keyframes subir { from { transform: translateY(24px); opacity: 0; } to { transform: none; opacity: 1; } }
    @media (prefers-reduced-motion: reduce) { .panel-mas { animation: none; } }
  `]
})
export class LayoutComponent implements OnInit {
  readonly auth = inject(AuthService);
  readonly guia = inject(GuiaService);
  private readonly router = inject(Router);

  readonly masAbierto = signal(false);
  readonly grupos = computed(() => gruposVisibles(GRUPOS_MENU, this.auth.esAdmin()));
  readonly inicial = computed(() => (this.auth.usuario()?.username ?? '?').charAt(0).toUpperCase());
  readonly tituloCuenta = computed(() => `Mi cuenta (${this.auth.esAdmin() ? 'administrador' : 'operario'})`);

  private readonly url = toSignal(
    this.router.events.pipe(filter(e => e instanceof NavigationEnd), map(e => e.urlAfterRedirects)),
    { initialValue: this.router.url }
  );
  readonly titulo = computed(() => tituloDeRuta(this.url()));

  /** Rol al día: sesiones abiertas antes de existir los roles, o un cambio de rol hecho por un administrador. */
  ngOnInit() { this.auth.refrescarUsuario(); }

  cerrarMas() { this.masAbierto.set(false); }

  logout() {
    this.cerrarMas();
    this.auth.logout();
    this.router.navigate(['/login']);
  }
}
