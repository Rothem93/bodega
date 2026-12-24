import { AfterViewInit, Component, ElementRef, Injector, afterNextRender, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Observable, map, of, switchMap, tap } from 'rxjs';
import { ApiService, mensajeError } from '../shared/api.service';
import { CampoValidadoDirective } from '../shared/campo-validado.directive';
import { CatalogoOpcionesService, Opcion } from '../shared/catalogo-opciones.service';
import { LectorCodigoComponent } from '../shared/lector-codigo.component';
import { NOMBRE_POR_TIPO } from '../shared/rutas';
import { TIPOS_MATERIAL, TipoStock, UNIDADES_PRODUCTO, esMaterial, infoStock, unidadElemento } from '../shared/stock';

interface Material { tipo: TipoStock; id: number; nombre: string; cantidad: number; unidad: string | null; }
type Modo = 'ALTA' | 'ASOCIAR';
interface Recibido { clave: number; nombre: string; cantidad: number; queda: number; unidad: string; marca: string | null; }
interface FichaSinCodigo { id: number; nombre: string; cantidad: number; codigoBarras: string | null; unidad?: string | null; }

/** Catálogo de tipos de cada material y el campo de su petición que lo guarda. */
const CATALOGO: Partial<Record<TipoStock, { ruta: string; campo: string }>> = {
  CORCHO: { ruta: 'tipos-corcho', campo: 'tipoCorchoId' },
  CANULA: { ruta: 'tipos-canula', campo: 'tipoCanulaId' },
  ETIQUETA: { ruta: 'tipos-etiqueta', campo: 'tipoEtiquetaId' },
  PRODUCTO_ENOLOGICO: { ruta: 'tipos-producto-enologico', campo: 'tipoProductoEnologicoId' },
  MATERIAL_AUXILIAR: { ruta: 'tipos-material-auxiliar', campo: 'tipoMaterialAuxiliarId' },
};

const FICHA_VACIA = {
  tipo: null as TipoStock | null, nombre: '', tipoCatalogoId: null as number | null, posicion: 'DELANTERA',
  unidad: 'UNIDAD' as string, fechaCaducidad: null as string | null, umbralWarning: null as number | null,
};

/**
 * Recepción de materiales: se escanea el código de cada paquete y se da entrada a su cantidad. Si el código no tiene
 * ficha, se crea en el momento o se asocia a una que ya exista sin código. Tras cada paquete queda lista para el siguiente, con la misma referencia.
 */
@Component({
  selector: 'app-recepcion',
  standalone: true,
  imports: [CampoValidadoDirective, LectorCodigoComponent, FormsModule, DecimalPipe, RouterLink],
  template: `
    <div class="card">
      <h2>Recepción de materiales</h2>
      <p style="color:#666; margin:8px 0 16px">Escanea el código de barras de cada paquete e indica cuánto entra. Si el código no se conoce, das de alta el material o se lo asocias a uno que ya exista.</p>

      <div class="form-group" data-guia="recepcion-referencia">
        <label for="recepcion-referencia">Albarán o proveedor</label>
        <input id="recepcion-referencia" [(ngModel)]="referencia" name="referencia" maxlength="255" autocomplete="off"
               placeholder="Se apunta en todos los paquetes que recibas">
      </div>

      <app-lector-codigo prefijo="recepcion" (leido)="buscar($event)" />

      @if (aviso()) { <div class="alert alert-success" role="status" style="margin-top:16px">{{ aviso() }}</div> }
      @if (error()) { <div class="alert alert-error" role="alert" style="margin-top:16px">{{ error() }}</div> }
    </div>

    @if (material(); as m) {
      <section class="card" aria-labelledby="recepcion-titulo-entrada" style="border-left:4px solid #6b2fa0">
        <h3 id="recepcion-titulo-entrada"><span class="badge badge-{{ m.tipo.toLowerCase() }}">{{ nombreTipo(m.tipo) }}</span> {{ m.nombre }}</h3>
        <form ngNativeValidate (ngSubmit)="guardar()" style="margin-top:12px">
          <div class="form-group"><label for="recepcion-cantidad">Cantidad que entra ({{ unidad() }}) *</label>
            <input #cantidadInput id="recepcion-cantidad" type="number" inputmode="decimal" [min]="paso()" [step]="paso()" [(ngModel)]="cantidad" name="cantidad" required>
            <small style="color:#666">Ahora hay {{ m.cantidad | number:'1.0-3' }} {{ unidad() }}@if (cantidad) { · quedará {{ m.cantidad + cantidad | number:'1.0-3' }}}</small>
          </div>
          <div style="display:flex; gap:8px; margin-top:16px">
            <button type="submit" class="btn btn-primary" [disabled]="guardando()">Dar entrada</button>
            <button type="button" class="btn btn-secondary" (click)="cancelar()">Cancelar</button>
          </div>
        </form>
      </section>
    } @else if (codigoNuevo()) {
      <section class="card" aria-labelledby="recepcion-titulo-alta" style="border-left:4px solid #6b2fa0">
        <h3 id="recepcion-titulo-alta">Código sin ficha: <code>{{ codigoNuevo() }}</code></h3>
        <p style="color:#666; margin:8px 0 16px">Ninguna ficha tiene este código. ¿Es un material nuevo o ya existe?</p>
        <div class="chips" role="group" aria-label="Qué hacer con el código" style="margin-bottom:16px">
          <button type="button" class="chip" [class.active]="modo() === 'ALTA'" [attr.aria-pressed]="modo() === 'ALTA'" (click)="elegirModo('ALTA')">Es nuevo</button>
          <button type="button" class="chip" [class.active]="modo() === 'ASOCIAR'" [attr.aria-pressed]="modo() === 'ASOCIAR'" (click)="elegirModo('ASOCIAR')">Ya existe</button>
        </div>
        <form ngNativeValidate (ngSubmit)="guardar()">
          <div class="form-row">
            <div class="form-group"><label for="recepcion-tipo">Qué es *</label>
              <select #tipoSelect id="recepcion-tipo" [(ngModel)]="ficha.tipo" name="tipo" (ngModelChange)="cambiarTipo()" required>
                <option [ngValue]="null">-- Seleccione --</option>
                @for (t of tipos; track t) { <option [ngValue]="t">{{ nombreTipo(t) }}</option> }
              </select>
            </div>
            @if (modo() === 'ALTA') {
              <div class="form-group"><label for="recepcion-nombre">Nombre *</label>
                <input id="recepcion-nombre" [(ngModel)]="ficha.nombre" name="nombre" required maxlength="255" autocomplete="off"></div>
            } @else if (ficha.tipo && sinCodigo()?.length) {
              <div class="form-group"><label for="recepcion-existente">Material *</label>
                <select id="recepcion-existente" [(ngModel)]="existente" name="existente" required>
                  <option [ngValue]="null">-- Seleccione --</option>
                  @for (e of sinCodigo(); track e.id) { <option [ngValue]="e">{{ e.nombre }}</option> }
                </select>
              </div>
            }
          </div>
          @if (modo() === 'ASOCIAR') {
            @if (existente; as e) {
              <div class="form-group"><label for="recepcion-cantidad">Cantidad que entra ({{ unidad() }}) *</label>
                <input id="recepcion-cantidad" type="number" inputmode="decimal" [min]="paso()" [step]="paso()" [(ngModel)]="cantidad" name="cantidad" required>
                <small style="color:#666">Ahora hay {{ e.cantidad | number:'1.0-3' }} {{ unidad() }}. El código quedará puesto en su ficha; si te equivocas, lo corrige un administrador.</small>
              </div>
            } @else if (ficha.tipo && sinCodigo()?.length === 0) {
              <p style="color:#666">No hay ninguna ficha de este tipo sin código. Si el material existe con otro código, da la entrada
                en <a routerLink="/movimientos" [queryParams]="{ accion: 'entrada', tipo: ficha.tipo }">Movimientos</a>.</p>
            }
          } @else if (ficha.tipo) {
            <div class="form-row">
              @if (ficha.tipo === 'PRODUCTO_ENOLOGICO') {
                <div class="form-group"><label for="recepcion-unidad">Unidad *</label>
                  <select id="recepcion-unidad" [(ngModel)]="ficha.unidad" name="unidad" required>
                    @for (u of unidades; track u.valor) { <option [ngValue]="u.valor">{{ u.nombre }} ({{ u.simbolo }})</option> }
                  </select>
                </div>
                <div class="form-group"><label for="recepcion-fechaCaducidad">Fecha de caducidad</label>
                  <input id="recepcion-fechaCaducidad" type="date" [(ngModel)]="ficha.fechaCaducidad" name="fechaCaducidad"></div>
              }
              @if (ficha.tipo === 'ETIQUETA') {
                <div class="form-group"><label for="recepcion-posicion">Posición *</label>
                  <select id="recepcion-posicion" [(ngModel)]="ficha.posicion" name="posicion" required>
                    <option value="DELANTERA">Delantera</option><option value="TRASERA">Trasera</option>
                  </select>
                </div>
              }
              <div class="form-group"><label for="recepcion-tipoCatalogo">Tipo</label>
                <select id="recepcion-tipoCatalogo" [(ngModel)]="ficha.tipoCatalogoId" name="tipoCatalogo">
                  <option [ngValue]="null">-</option>
                  @for (o of opciones(); track o.id) { <option [ngValue]="o.id">{{ o.nombre }}</option> }
                </select>
              </div>
            </div>
            <div class="form-row">
              <div class="form-group"><label for="recepcion-cantidad">Cantidad que entra ({{ unidad() }}) *</label>
                <input id="recepcion-cantidad" type="number" inputmode="decimal" [min]="paso()" [step]="paso()" [(ngModel)]="cantidad" name="cantidad" required></div>
              <div class="form-group"><label for="recepcion-umbral">Avisar cuando queden ({{ unidad() }})</label>
                <input id="recepcion-umbral" type="number" inputmode="decimal" min="0" [step]="paso()" [(ngModel)]="ficha.umbralWarning" name="umbralWarning"></div>
            </div>
          }
          <div style="display:flex; gap:8px; margin-top:16px">
            <button type="submit" class="btn btn-primary" [disabled]="guardando() || !ficha.tipo || (modo() === 'ASOCIAR' && !existente)">{{ modo() === 'ALTA' ? 'Dar de alta y recibir' : 'Asociar y recibir' }}</button>
            <button type="button" class="btn btn-secondary" (click)="cancelar()">Cancelar</button>
          </div>
        </form>
      </section>
    }

    @if (recibidos().length) {
      <section class="card" aria-labelledby="recepcion-titulo-recibidos">
        <h3 id="recepcion-titulo-recibidos">Recibido ahora</h3>
        <div class="table-responsive"><table>
          <thead><tr><th>Material</th><th>Entra</th><th>Queda</th></tr></thead>
          <tbody>
            @for (r of recibidos(); track r.clave) {
              <tr><td>{{ r.nombre }} @if (r.marca) { <span class="badge badge-COMPLETADA">{{ r.marca }}</span> }</td>
                <td>+{{ r.cantidad | number:'1.0-3' }} {{ r.unidad }}</td><td>{{ r.queda | number:'1.0-3' }} {{ r.unidad }}</td></tr>
            }
          </tbody>
        </table></div>
      </section>
    }
  `
})
export class RecepcionComponent implements AfterViewInit {
  private readonly api = inject(ApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly catalogo = inject(CatalogoOpcionesService);
  private readonly injector = inject(Injector);
  private readonly lector = viewChild.required(LectorCodigoComponent);
  private readonly cantidadInput = viewChild<ElementRef<HTMLInputElement>>('cantidadInput');
  private readonly tipoSelect = viewChild<ElementRef<HTMLSelectElement>>('tipoSelect');

  readonly tipos = TIPOS_MATERIAL;
  readonly unidades = UNIDADES_PRODUCTO;

  referencia = '';
  cantidad: number | null = null;
  ficha = { ...FICHA_VACIA };
  /** Ficha del código leído, para darle entrada. */
  material = signal<Material | null>(null);
  /** Código leído que no tiene ficha: se pide su alta. */
  codigoNuevo = signal<string | null>(null);
  recibidos = signal<Recibido[]>([]);
  aviso = signal<string | null>(null);
  error = signal<string | null>(null);
  guardando = signal(false);
  /** Qué hacer con un código sin ficha. */
  modo = signal<Modo>('ALTA');
  /** Fichas del tipo elegido a las que se puede asociar el código; nulo mientras se cargan. */
  sinCodigo = signal<FichaSinCodigo[] | null>(null);
  existente: FichaSinCodigo | null = null;
  /** Lo que ya se ha guardado de esta recepción, aunque su entrada falle y se reintente. */
  private hecho: Modo | null = null;
  /** Última lectura: descarta la respuesta de una anterior que llegue tarde. */
  private lectura = 0;

  /** /recepcion?codigo=X viene del escáner. */
  ngAfterViewInit() {
    const codigo = this.route.snapshot.queryParamMap.get('codigo');
    if (codigo) queueMicrotask(() => { this.lector().codigo.set(codigo); this.buscar(codigo); });
  }

  nombreTipo(tipo: TipoStock): string { return NOMBRE_POR_TIPO[tipo.toLowerCase()]; }

  private tipoActual(): TipoStock | null { return this.material()?.tipo ?? this.ficha.tipo; }

  unidad(): string {
    const nueva = this.ficha.tipo === 'PRODUCTO_ENOLOGICO' ? this.ficha : null;
    return unidadElemento(this.tipoActual(), this.material() ?? (this.modo() === 'ASOCIAR' ? this.existente : nueva));
  }

  paso(): number { return infoStock(this.tipoActual())?.enteros === false ? 0.001 : 1; }

  opciones(): Opcion[] {
    const catalogo = this.ficha.tipo && CATALOGO[this.ficha.tipo];
    return catalogo ? this.catalogo.opciones(catalogo.ruta)() : [];
  }

  elegirModo(modo: Modo) {
    this.modo.set(modo);
    this.error.set(null);
    this.cargarSinCodigo();
  }

  cambiarTipo() {
    this.ficha.tipoCatalogoId = null;
    this.cargarSinCodigo();
  }

  private cargarSinCodigo() {
    this.existente = null;
    this.sinCodigo.set(null);
    const tipo = this.ficha.tipo;
    if (this.modo() !== 'ASOCIAR' || !tipo) return;
    this.api.getPage<FichaSinCodigo>(infoStock(tipo)!.api, 0, 500).subscribe({
      next: p => { if (this.ficha.tipo === tipo) this.sinCodigo.set(p.content.filter(e => !e.codigoBarras)); },
      error: err => this.error.set(mensajeError(err, 'No se pudieron cargar los materiales'))
    });
  }

  buscar(codigo: string) {
    // Con una entrada en marcha, un lector USB no debe cambiar el material que se está guardando.
    if (this.guardando()) return;
    this.cancelar();
    this.aviso.set(null);
    const lectura = ++this.lectura;
    this.api.escanear(codigo).subscribe({
      next: r => {
        if (lectura !== this.lectura) return;
        if (!esMaterial(r.tipo)) {
          this.error.set(`Este código es de otra cosa (${(NOMBRE_POR_TIPO[r.tipo] ?? r.tipo).toLowerCase()}: ${r.nombre}), no de un material.`);
          return;
        }
        const detalle = r.detalle as { cantidad: number; unidad?: string | null };
        this.material.set({ tipo: r.tipo.toUpperCase() as TipoStock, id: r.id, nombre: r.nombre, cantidad: detalle.cantidad, unidad: detalle.unidad ?? null });
        this.enfocar(() => this.cantidadInput());
      },
      error: err => {
        if (lectura !== this.lectura) return;
        if (err?.status !== 404) {
          this.error.set(mensajeError(err, 'No se pudo buscar el código. Inténtalo de nuevo.'));
          return;
        }
        this.codigoNuevo.set(codigo);
        this.enfocar(() => this.tipoSelect());
      }
    });
  }

  cancelar() {
    this.lectura++;
    this.material.set(null);
    this.codigoNuevo.set(null);
    this.error.set(null);
    this.cantidad = null;
    this.ficha = { ...FICHA_VACIA };
    this.modo.set('ALTA');
    this.sinCodigo.set(null);
    this.existente = null;
    this.hecho = null;
  }

  guardar() {
    const cantidad = this.cantidad;
    if (this.guardando() || !cantidad || cantidad <= 0) return;
    if (!this.material() && this.modo() === 'ASOCIAR' && !this.existente) return;
    this.guardando.set(true);
    this.error.set(null);
    this.resolverMaterial().pipe(
      switchMap(m => this.api.post<{ cantidadResultante: number }>('movimientos/entrada', {
        tipo: m.tipo, entidadId: m.id, cantidad, referencia: this.referencia.trim() || null, observaciones: null
      }).pipe(map(mov => ({ m, queda: mov.cantidadResultante }))))
    ).subscribe({
      next: ({ m, queda }) => {
        const unidad = unidadElemento(m.tipo, m);
        this.recibidos.update(r => [{ clave: r.length, nombre: m.nombre, cantidad, queda, unidad, marca: this.hecho && (this.hecho === 'ALTA' ? 'Nuevo' : 'Código asociado') }, ...r]);
        this.guardando.set(false);
        this.cancelar();
        this.lector().codigo.set('');
        this.aviso.set(`Recibido: ${cantidad} ${unidad} de ${m.nombre}. Escanea el siguiente paquete.`);
      },
      error: err => {
        this.guardando.set(false);
        const motivo = mensajeError(err, 'No se pudo guardar la entrada');
        this.error.set(!this.hecho ? motivo
          : `${this.hecho === 'ALTA' ? 'La ficha está creada' : 'El código está asociado'}, pero falta la entrada: ${motivo}`);
      }
    });
  }

  /**
   * Material al que dar entrada; si el código no tenía ficha, la crea o se lo asocia antes. La nueva se crea a 0 y la cantidad llega con la entrada, para que el historial guarde el albarán. Si la entrada
   * falla, la ficha ya está en {@link material} y al reintentar solo se repite la entrada.
   */
  private resolverMaterial(): Observable<Material> {
    const conocido = this.material();
    if (conocido) return of(conocido);
    return (this.modo() === 'ALTA' ? this.crear() : this.asociar()).pipe(
      tap(m => { this.hecho = this.modo(); this.material.set(m); })
    );
  }

  private asociar(): Observable<Material> {
    const { id, nombre, cantidad, unidad } = this.existente!;
    const tipo = this.ficha.tipo!;
    return this.api.post('escaneo/asociar', { tipo, entidadId: id, codigo: this.codigoNuevo() }).pipe(
      map(() => ({ tipo, id, nombre, cantidad, unidad: unidad ?? null }))
    );
  }

  private crear(): Observable<Material> {
    const f = this.ficha;
    const tipo = f.tipo!;
    return this.api.post<{ id: number; nombre: string; unidad?: string | null }>(infoStock(tipo)!.api, {
      nombre: f.nombre.trim(), cantidad: 0, umbralWarning: f.umbralWarning, codigoBarras: this.codigoNuevo(),
      [CATALOGO[tipo]!.campo]: f.tipoCatalogoId,
      ...(tipo === 'ETIQUETA' ? { posicion: f.posicion } : {}),
      ...(tipo === 'PRODUCTO_ENOLOGICO' ? { unidad: f.unidad, fechaCaducidad: f.fechaCaducidad || null } : {}),
    }).pipe(
      map(r => ({ tipo, id: r.id, nombre: r.nombre, cantidad: 0, unidad: r.unidad ?? null }))
    );
  }

  private enfocar(campo: () => ElementRef<HTMLElement> | undefined) {
    afterNextRender(() => campo()?.nativeElement.focus(), { injector: this.injector });
  }
}
