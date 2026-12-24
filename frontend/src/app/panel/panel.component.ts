import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { SiAdminDirective } from '../auth/si-admin.directive';
import { ApiService, mensajeError } from '../shared/api.service';
import { NOMBRE_POR_TIPO, RUTA_POR_TIPO } from '../shared/rutas';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';
import { GuiaService } from '../shared/guia/guia.service';
import { RECORRIDO_GENERAL } from '../shared/guia/recorridos';
import { Analisis, PARAMETROS } from '../analisis/analisis.component';

interface Barrica { id: number; nombre: string; cantidad: number; capacidad: number; umbralWarning: number; }
interface StockBajo { tipo: string; id: number; nombre: string; cantidad: number; umbralWarning: number; unidad: string; }
interface Producto { id: number; nombre: string; cantidad: number; fechaCaducidad: string; }
interface Tarea {
  id: number; tipo: string; fechaProgramada: string; barricaId: number | null;
  observaciones: string | null; errorDetalle: string | null;
}
interface Panel {
  fecha: string;
  barricasBajoUmbral: Barrica[];
  stockBajo: StockBajo[];
  productosCaducados: Producto[];
  productosPorCaducar: Producto[];
  tareasConError: Tarea[];
  totalTareasConError: number;
  tareasPendientesHoy: Tarea[];
  /** Puede faltar con un backend anterior a los análisis. */
  analisisFueraDeRango?: Analisis[];
  crianzaCumplida?: Crianza[];
}
interface Crianza {
  barricaId: number; barricaNombre: string; vinoId: number; vinoNombre: string; fechaLlenado: string;
  mesesCrianza: number; cumplida: string;
}

const NOMBRE_TAREA: Record<string, string> = {
  VACIADO: 'Vaciado', LLENADO: 'Llenado', LIMPIADO: 'Limpieza', QUIMICOS_CONTROLES: 'Químicos / controles', EMBOTELLADO: 'Embotellado'
};

/** Pantalla de inicio: acceso al escáner y alertas de GET /api/panel. */
@Component({
  selector: 'app-panel',
  standalone: true,
  imports: [CampoValidadoDirective, FormsModule, CommonModule, RouterLink, SiAdminDirective],
  template: `
    <!-- El escáner sigue siendo la entrada principal: queda arriba y con el código manual a mano. -->
    <div class="card" style="display:flex; gap:12px; align-items:center; flex-wrap:wrap; border-left:4px solid #6b2fa0">
      <a class="btn btn-primary" routerLink="/scanner" data-guia="panel-escanear" style="text-decoration:none; font-size:16px; padding:12px 20px">📷 Escanear</a>
      <a class="btn btn-secondary" routerLink="/recepcion" style="text-decoration:none; font-size:16px; padding:12px 20px">📦 Recibir material</a>
      <form ngNativeValidate role="search" data-guia="panel-codigo" aria-label="Buscar por código de barras" (ngSubmit)="buscar()" style="display:flex; gap:8px; flex:1; min-width:240px">
        <input [(ngModel)]="codigo" name="codigo" aria-label="Código de barras" placeholder="…o escribe un código de barras"
               autocomplete="off" autocapitalize="none" spellcheck="false" enterkeyhint="search">
        <button type="submit" class="btn btn-secondary" [disabled]="!codigo.trim()">Buscar</button>
      </form>
    </div>

    @if (ofrecerGuia()) {
      <section class="card bienvenida" aria-labelledby="panel-bienvenida">
        <h2 id="panel-bienvenida">¿Primera vez por aquí?</h2>
        <p>Te enseñamos en un minuto dónde está cada cosa. Luego puedes volver a verlo con el botón "Guía" de cualquier pantalla.</p>
        <div style="display:flex; gap:8px; flex-wrap:wrap">
          <button type="button" class="btn btn-primary" (click)="empezarGuia()">Empezar el recorrido</button>
          <button type="button" class="btn btn-secondary" (click)="descartarGuia()">Ahora no</button>
        </div>
      </section>
    }

    <div class="card" data-guia="panel-alertas">
      <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:12px">
        <h2>Alertas</h2>
        <button class="btn btn-secondary btn-sm" (click)="cargar()">Actualizar</button>
      </div>
      @if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }

      @if (panel(); as p) {
        @if (totalAlertas() === 0) {
          <div class="alert alert-success" role="status">Todo en orden: sin stock bajo, caducidades ni tareas pendientes para hoy.</div>
        }

        @if (p.tareasConError.length) {
          <h3 class="seccion">
            Tareas con error ({{ p.totalTareasConError }})
            <a [routerLink]="['/tareas']" [queryParams]="{ estado: 'ERROR' }">Ver todas</a>
          </h3>
          <ul class="alertas">
            @for (t of p.tareasConError; track t.id) {
              <li class="grave">
                <strong>{{ nombreTarea(t.tipo) }}</strong> del {{ t.fechaProgramada | date:'dd/MM/yyyy HH:mm' }}
                <div class="detalle">{{ t.errorDetalle ?? 'Sin detalle' }}</div>
              </li>
            }
          </ul>
        }

        @if (p.tareasPendientesHoy.length) {
          <h3 class="seccion">
            Tareas pendientes hasta hoy ({{ p.tareasPendientesHoy.length }})
            <a [routerLink]="['/tareas']" [queryParams]="{ estado: 'PENDIENTE' }">Ver tareas</a>
          </h3>
          <ul class="alertas">
            @for (t of p.tareasPendientesHoy; track t.id) {
              <li [class.grave]="vencida(t)">
                <strong>{{ nombreTarea(t.tipo) }}</strong> · {{ t.fechaProgramada | date:'dd/MM/yyyy HH:mm' }}
                @if (vencida(t)) { <span class="etiqueta-roja">vencida</span> }
                @if (t.observaciones) { <div class="detalle">{{ t.observaciones }}</div> }
              </li>
            }
          </ul>
        }

        @if (p.analisisFueraDeRango?.length) {
          <h3 class="seccion">Análisis fuera de rango ({{ p.analisisFueraDeRango!.length }}) <a routerLink="/analisis">Ver análisis</a></h3>
          <ul class="alertas">
            @for (a of p.analisisFueraDeRango!; track a.id) {
              <li class="grave">
                <a routerLink="/analisis" [queryParams]="{ barricaId: a.barricaId }"><strong>{{ nombreRecipiente(a.barricaId) }}</strong></a>
                · {{ a.fecha | date:'dd/MM/yyyy' }}
                <div class="detalle">{{ textoFuera(a) }}</div>
              </li>
            }
          </ul>
        }

        @if (p.crianzaCumplida?.length) {
          <h3 class="seccion">Crianza cumplida ({{ p.crianzaCumplida!.length }})</h3>
          <ul class="alertas">
            @for (c of p.crianzaCumplida!; track c.barricaId) {
              <li>
                <a routerLink="/barricas" [queryParams]="{ editar: c.barricaId }"><strong>{{ c.barricaNombre }}</strong></a>:
                {{ c.vinoNombre }} lleva desde el {{ c.fechaLlenado | date:'dd/MM/yyyy' }} ({{ c.mesesCrianza }} meses cumplidos el {{ c.cumplida | date:'dd/MM/yyyy' }})
                <div *siAdmin class="detalle"><a routerLink="/embotellar" [queryParams]="{ vinoId: c.vinoId }">Embotellar</a> · <a routerLink="/operaciones" [queryParams]="{ origen: c.barricaId }">Trasegar</a></div>
              </li>
            }
          </ul>
        }

        @if (p.barricasBajoUmbral.length) {
          <h3 class="seccion">Recipientes bajo umbral ({{ p.barricasBajoUmbral.length }}) <a routerLink="/barricas">Ver recipientes</a></h3>
          <ul class="alertas">
            @for (b of p.barricasBajoUmbral; track b.id) {
              <li><a routerLink="/barricas" [queryParams]="{ editar: b.id }"><strong>{{ b.nombre }}</strong></a>: {{ b.cantidad }} L de {{ b.capacidad }} L (aviso en {{ b.umbralWarning }} L)</li>
            }
          </ul>
        }

        @if (p.stockBajo.length) {
          <h3 class="seccion">Materiales con poco stock ({{ p.stockBajo.length }})</h3>
          <ul class="alertas">
            @for (s of p.stockBajo; track s.tipo + s.id) {
              <li [class.grave]="s.cantidad === 0">
                <span class="badge badge-{{ s.tipo }}">{{ nombreTipo(s.tipo) }}</span>
                <a [routerLink]="ruta(s.tipo)" [queryParams]="{ editar: s.id }"><strong>{{ s.nombre }}</strong></a>:
                {{ s.cantidad === 0 ? 'agotado' : s.cantidad + ' ' + s.unidad }} (aviso en {{ s.umbralWarning }} {{ s.unidad }})
              </li>
            }
          </ul>
        }

        @if (p.productosCaducados.length || p.productosPorCaducar.length) {
          <h3 class="seccion">Productos enológicos <a routerLink="/productos-enologicos">Ver productos</a></h3>
          <ul class="alertas">
            @for (pr of p.productosCaducados; track pr.id) {
              <li class="grave"><strong>{{ pr.nombre }}</strong>: caducado el {{ pr.fechaCaducidad | date:'dd/MM/yyyy' }}</li>
            }
            @for (pr of p.productosPorCaducar; track pr.id) {
              <li><strong>{{ pr.nombre }}</strong>: caduca el {{ pr.fechaCaducidad | date:'dd/MM/yyyy' }}</li>
            }
          </ul>
        }
      } @else if (!error()) {
        <p style="color:#888">Cargando…</p>
      }
    </div>
  `,
  styles: [`
    .seccion { font-size: 15px; margin: 16px 0 8px; display: flex; gap: 12px; align-items: baseline; }
    .seccion a { font-size: 13px; font-weight: normal; color: #6b2fa0; }
    .alertas { list-style: none; display: flex; flex-direction: column; gap: 6px; }
    .alertas li { padding: 8px 12px; border-radius: 6px; background: #fff8e1; border-left: 3px solid #f9a825; }
    .alertas li.grave { background: #ffebee; border-left-color: #c62828; }
    .alertas a { color: inherit; }
    .detalle { color: #666; font-size: 13px; margin-top: 2px; }
    .etiqueta-roja { color: #c62828; font-size: 12px; font-weight: 600; margin-left: 6px; }
  `]
})
export class PanelComponent implements OnInit {
  panel = signal<Panel | null>(null);
  private readonly recipientes = signal<{ id: number; nombre: string }[]>([]);
  error = signal<string | null>(null);
  codigo = '';

  totalAlertas = computed(() => {
    const p = this.panel();
    if (!p) return 0;
    return p.tareasConError.length + p.tareasPendientesHoy.length + p.barricasBajoUmbral.length
      + p.stockBajo.length + p.productosCaducados.length + p.productosPorCaducar.length
      + (p.analisisFueraDeRango?.length ?? 0) + (p.crianzaCumplida?.length ?? 0);
  });

  private readonly guia = inject(GuiaService);
  readonly ofrecerGuia = signal(this.guia.pendiente());

  constructor(private api: ApiService, private router: Router) {}

  empezarGuia() {
    this.ofrecerGuia.set(false);
    this.guia.iniciar(RECORRIDO_GENERAL);
  }

  descartarGuia() {
    this.ofrecerGuia.set(false);
    this.guia.descartar();
  }

  ngOnInit() { this.cargar(); }

  cargar() {
    this.error.set(null);
    this.api.get<Panel>('panel').subscribe({
      next: p => {
        this.panel.set(p);
        // Los análisis solo traen el id del recipiente: el nombre se lee aparte, y solo si hace falta.
        if (p.analisisFueraDeRango?.length) {
          this.api.getPage<{ id: number; nombre: string }>('barricas', 0, 500).subscribe(r => this.recipientes.set(r.content));
        }
      },
      error: err => this.error.set(mensajeError(err, 'No se pudieron cargar las alertas'))
    });
  }

  buscar() {
    this.router.navigate(['/scanner'], { queryParams: { codigo: this.codigo.trim() } });
  }

  vencida(t: Tarea): boolean {
    return new Date(t.fechaProgramada).getTime() < Date.now();
  }

  nombreTarea(tipo: string): string { return NOMBRE_TAREA[tipo] ?? tipo; }
  nombreTipo(tipo: string): string { return NOMBRE_POR_TIPO[tipo] ?? tipo; }
  ruta(tipo: string): string { return RUTA_POR_TIPO[tipo] ?? '/'; }

  nombreRecipiente(id: number): string { return this.recipientes().find(r => r.id === id)?.nombre ?? `Recipiente #${id}`; }

  textoFuera(a: Analisis): string {
    return a.fueraDeRango.map(f => {
      const p = PARAMETROS.find(x => x.valor === f.parametro);
      const limite = f.maximo != null && f.valor > f.maximo ? `máx. ${f.maximo}` : `mín. ${f.minimo}`;
      return `${p?.nombre ?? f.parametro} ${f.valor}${p?.unidad ? ' ' + p.unidad : ''} (${limite})`;
    }).join(' · ');
  }
}
