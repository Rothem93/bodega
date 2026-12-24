import { Routes } from '@angular/router';
import { adminGuard, authGuard } from './auth/auth.guard';

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./auth/login.component').then(m => m.LoginComponent) },
  {
    path: '',
    loadComponent: () => import('./layout/layout.component').then(m => m.LayoutComponent),
    canActivate: [authGuard],
    children: [
      { path: '', redirectTo: 'panel', pathMatch: 'full' },
      { path: 'panel', loadComponent: () => import('./panel/panel.component').then(m => m.PanelComponent) },
      { path: 'scanner', loadComponent: () => import('./scanner/scanner.component').then(m => m.ScannerComponent) },
      { path: 'recepcion', loadComponent: () => import('./recepcion/recepcion.component').then(m => m.RecepcionComponent) },
      { path: 'barricas', loadComponent: () => import('./barrica/barrica-list.component').then(m => m.BarricaListComponent) },
      { path: 'botellas', loadComponent: () => import('./botella/botella-list.component').then(m => m.BotellaListComponent) },
      { path: 'corchos', loadComponent: () => import('./corcho/corcho-list.component').then(m => m.CorchoListComponent) },
      { path: 'canulas', loadComponent: () => import('./canula/canula-list.component').then(m => m.CanulaListComponent) },
      { path: 'etiquetas', loadComponent: () => import('./etiqueta/etiqueta-list.component').then(m => m.EtiquetaListComponent) },
      { path: 'vinos', loadComponent: () => import('./vino/vino-list.component').then(m => m.VinoListComponent) },
      { path: 'lotes', loadComponent: () => import('./lote/lote-list.component').then(m => m.LoteListComponent) },
      { path: 'productos-enologicos', loadComponent: () => import('./producto-enologico/producto-enologico-list.component').then(m => m.ProductoEnologicoListComponent) },
      { path: 'materiales-auxiliares', loadComponent: () => import('./material-auxiliar/material-auxiliar-list.component').then(m => m.MaterialAuxiliarListComponent) },
      { path: 'movimientos', loadComponent: () => import('./movimiento/movimiento-list.component').then(m => m.MovimientoListComponent) },
      { path: 'ventas', loadComponent: () => import('./venta/venta-list.component').then(m => m.VentaListComponent) },
      { path: 'tareas', loadComponent: () => import('./tarea/tarea-list.component').then(m => m.TareaListComponent) },
      { path: 'usuarios', loadComponent: () => import('./usuario/usuario-list.component').then(m => m.UsuarioListComponent), canActivate: [adminGuard] },
      { path: 'cuenta', loadComponent: () => import('./cuenta/cuenta.component').then(m => m.CuentaComponent) },
      { path: 'catalogo', loadComponent: () => import('./catalogo/catalogo.component').then(m => m.CatalogoComponent) },
      { path: 'codigos', loadComponent: () => import('./codigos/codigos.component').then(m => m.CodigosComponent), canActivate: [adminGuard] },
      { path: 'analisis', loadComponent: () => import('./analisis/analisis.component').then(m => m.AnalisisComponent) },
      { path: 'exportar', loadComponent: () => import('./exportacion/exportacion.component').then(m => m.ExportacionComponent) },
      { path: 'trazabilidad', loadComponent: () => import('./trazabilidad/trazabilidad.component').then(m => m.TrazabilidadComponent) },
      { path: 'operaciones', loadComponent: () => import('./operacion/operacion.component').then(m => m.OperacionComponent) },
      { path: 'embotellar', loadComponent: () => import('./embotellar/embotellar.component').then(m => m.EmbotellarComponent), canActivate: [adminGuard] },
    ]
  },
  { path: '**', redirectTo: '' }
];
