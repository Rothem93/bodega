import { Component, OnInit, signal, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { CommonModule } from '@angular/common';
import { SiAdminDirective } from '../auth/si-admin.directive';
import { ActivatedRoute, Router } from '@angular/router';
import { ApiService, Page, mensajeError } from '../shared/api.service';
import { CatalogoOpcionesService, Opcion } from '../shared/catalogo-opciones.service';
import { ConfirmacionService } from '../shared/confirmacion.service';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';

interface Catalogo { ruta: string; nombre: string; }

/** Un único componente para todos los catálogos de tipos; las pestañas salen de GET /api/catalogo. */
@Component({
  selector: 'app-catalogo',
  standalone: true,
  imports: [CampoValidadoDirective, FormsModule, CommonModule, SiAdminDirective],
  template: `
    <div class="card">
      <h2 style="margin-bottom:16px">Catálogo</h2>

      <div class="chips">
        @for (c of catalogos(); track c.ruta) {
          <button class="chip" [class.active]="c.ruta === ruta()" (click)="elegir(c.ruta)">{{ c.nombre }}</button>
        }
      </div>

      @if (ruta()) {
        <form ngNativeValidate *siAdmin (ngSubmit)="crear()" style="display:flex; gap:8px; margin-bottom:12px">
          <input [(ngModel)]="nuevo" name="nuevo" placeholder="Nuevo tipo…" maxlength="255">
          <button type="submit" class="btn btn-primary" [disabled]="guardando() || !nuevo.trim()" style="white-space:nowrap">Añadir</button>
        </form>

        @if (aviso()) { <div class="alert alert-success" role="status">{{ aviso() }}</div> }
        @if (error()) { <div class="alert alert-error" role="alert">{{ error() }}</div> }

        <div class="table-responsive"><table>
          <thead><tr><th>Nombre</th><th style="width:1%">Acciones</th></tr></thead>
          <tbody>
            @for (t of items(); track t.id) {
              <tr>
                <td>
                  @if (editandoId() === t.id) {
                    <!-- keydown con isComposing: el Enter que confirma una composición IME no guarda. -->
                    <input [(ngModel)]="nombreEditado" [attr.aria-label]="'Nuevo nombre de ' + t.nombre" maxlength="255"
                           (keydown.enter)="!$any($event).isComposing && renombrar(t)" (keydown.escape)="editandoId.set(null)">
                  } @else {
                    {{ t.nombre }}
                  }
                </td>
                <td style="white-space:nowrap">
                  @if (editandoId() === t.id) {
                    <button class="btn btn-primary btn-sm" (click)="renombrar(t)" [disabled]="guardando() || !nombreEditado.trim()">Guardar</button>
                    <button class="btn btn-secondary btn-sm" (click)="editandoId.set(null)" style="margin-left:4px">Cancelar</button>
                  } @else {
                    <button *siAdmin class="btn btn-secondary btn-sm" (click)="editar(t)">Renombrar</button>
                    <button *siAdmin class="btn btn-danger btn-sm" (click)="eliminar(t)" style="margin-left:4px">Eliminar</button>
                  }
                </td>
              </tr>
            } @empty {
              <tr><td colspan="2" style="text-align:center; color:#888">No hay tipos en este catálogo.</td></tr>
            }
          </tbody>
        </table></div>
        @if (page() && page()!.totalPages > 1) {
          <div style="display:flex; justify-content:center; gap:8px; margin-top:16px">
            <button class="btn btn-secondary btn-sm" [disabled]="currentPage() === 0" (click)="load(currentPage() - 1)">Anterior</button>
            <span style="padding:4px 8px">{{ currentPage() + 1 }} / {{ page()!.totalPages }}</span>
            <button class="btn btn-secondary btn-sm" [disabled]="currentPage() >= page()!.totalPages - 1" (click)="load(currentPage() + 1)">Siguiente</button>
          </div>
        }
      }
    </div>
  `
})
export class CatalogoComponent implements OnInit {
  catalogos = signal<Catalogo[]>([]);
  ruta = signal<string | null>(null);
  items = signal<Opcion[]>([]);
  page = signal<Page<Opcion> | null>(null);
  currentPage = signal(0);
  editandoId = signal<number | null>(null);
  aviso = signal<string | null>(null);
  error = signal<string | null>(null);
  readonly guardando = signal(false);
  nuevo = '';
  nombreEditado = '';

  private readonly confirmacion = inject(ConfirmacionService);
  constructor(private api: ApiService, private opciones: CatalogoOpcionesService,
              private route: ActivatedRoute, private router: Router) {}

  ngOnInit() {
    // La pestaña va en la URL (/catalogo?tipo=tipos-corcho) para poder enlazarla y volver a ella.
    const pedido = this.route.snapshot.queryParamMap.get('tipo');
    this.api.get<Catalogo[]>('catalogo').subscribe({
      next: lista => {
        this.catalogos.set(lista);
        const inicial = lista.find(c => c.ruta === pedido) ?? lista[0];
        if (inicial) this.elegir(inicial.ruta);
      },
      error: err => this.error.set(mensajeError(err, 'No se pudieron cargar los catálogos'))
    });
  }

  elegir(ruta: string) {
    this.ruta.set(ruta);
    this.editandoId.set(null);
    this.nuevo = '';
    this.router.navigate([], { queryParams: { tipo: ruta }, replaceUrl: true });
    this.load(0);
  }

  load(page: number, limpiarAvisos = true) {
    if (limpiarAvisos) { this.aviso.set(null); this.error.set(null); }
    this.api.getPage<Opcion>(`catalogo/${this.ruta()}`, page, 50).subscribe({
      next: p => { this.page.set(p); this.items.set(p.content); this.currentPage.set(p.number); },
      error: err => this.error.set(mensajeError(err, 'No se pudo cargar el catálogo'))
    });
  }

  crear() {
    const nombre = this.nuevo.trim();
    if (!nombre || this.guardando()) return;
    this.guardando.set(true);
    this.api.post<Opcion>(`catalogo/${this.ruta()}`, { nombre }).pipe(finalize(() => this.guardando.set(false))).subscribe({
      next: t => { this.nuevo = ''; this.cambiado(`Añadido '${t.nombre}'.`); },
      error: err => this.error.set(mensajeError(err))
    });
  }

  editar(t: Opcion) {
    this.editandoId.set(t.id);
    this.nombreEditado = t.nombre;
  }

  renombrar(t: Opcion) {
    const nombre = this.nombreEditado.trim();
    if (!nombre || this.guardando()) return;
    this.guardando.set(true);
    this.api.put<Opcion>(`catalogo/${this.ruta()}/${t.id}`, { nombre }).pipe(finalize(() => this.guardando.set(false))).subscribe({
      next: r => { this.editandoId.set(null); this.cambiado(`'${t.nombre}' ahora se llama '${r.nombre}'.`); },
      error: err => this.error.set(mensajeError(err))
    });
  }

  /** Si algún registro usa el tipo, el backend responde 409 diciendo cuántos y de qué. */
  async eliminar(t: Opcion) {
    if (!(await this.confirmacion.pedir(`¿Eliminar «${t.nombre}»?`, { aceptar: 'Eliminar', peligro: true }))) return;
    this.api.delete(`catalogo/${this.ruta()}/${t.id}`).subscribe({
      next: () => this.cambiado(`Eliminado '${t.nombre}'.`),
      error: err => { this.aviso.set(null); this.error.set(mensajeError(err)); }
    });
  }

  private cambiado(mensaje: string) {
    this.error.set(null);
    this.aviso.set(mensaje);
    this.opciones.refrescar(this.ruta()!);
    this.load(this.currentPage(), false);
  }
}
