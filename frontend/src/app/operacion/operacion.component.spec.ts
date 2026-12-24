import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { OperacionComponent, sumarLitros } from './operacion.component';
import { ConfirmacionService } from '../shared/confirmacion.service';

const pagina = <T>(content: T[]) => ({ content, totalElements: content.length, totalPages: 1, number: 0, size: 20 });
const PRODUCTOS = [
  { id: 20, nombre: 'Metabisulfito', cantidad: 100, unidad: 'GRAMO', fechaCaducidad: null },
  { id: 21, nombre: 'Bentonita', cantidad: 2, unidad: 'KILOGRAMO', fechaCaducidad: null },
  { id: 22, nombre: 'Viejo', cantidad: 5, unidad: 'GRAMO', fechaCaducidad: '2000-01-01' },
];
const RECIPIENTES = [
  { id: 1, nombre: 'A', tipoRecipiente: 'BARRICA', capacidad: 225, cantidad: 225, vinoId: 7 },
  { id: 2, nombre: 'B', tipoRecipiente: 'BARRICA', capacidad: 225, cantidad: 0, vinoId: null },
  { id: 3, nombre: 'C', tipoRecipiente: 'DEPOSITO', capacidad: 1000, cantidad: 100, vinoId: 7 },
  { id: 4, nombre: 'Otro vino', tipoRecipiente: 'BARRICA', capacidad: 225, cantidad: 50, vinoId: 8 },
  { id: 5, nombre: 'Llena', tipoRecipiente: 'TINA', capacidad: 225, cantidad: 225, vinoId: 7 },
];

describe('sumarLitros', () => {
  it('suma milésimas sin errores de coma flotante y trata vacíos como 0', () => {
    expect(sumarLitros([0.1, 0.2, null])).toBe(0.3);
    expect(sumarLitros([150, 72, 3])).toBe(225);
  });
});

describe('OperacionComponent: trasiego', () => {
  beforeEach(() => localStorage.setItem('bodega_usuario', JSON.stringify({ username: 'admin', nombre: null, rol: 'ADMIN' })));
  afterEach(() => localStorage.clear());
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let componente: OperacionComponent;

  const texto = () => (harness.routeNativeElement as HTMLElement).textContent ?? '';

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(), provideHttpClientTesting(),
        provideRouter([{ path: 'operaciones', component: OperacionComponent }, { path: 'fuera', children: [] }])
      ]
    });
    http = TestBed.inject(HttpTestingController);
    jest.spyOn(TestBed.inject(ConfirmacionService), 'pedir').mockResolvedValue(true);
    harness = await RouterTestingHarness.create();
    componente = await harness.navigateByUrl('/operaciones?origen=1', OperacionComponent);
    responder();
    // Los tipos de vino (para un coupage con vino nuevo) se piden una vez y quedan en caché.
    http.expectOne(r => r.url === '/api/catalogo/tipos-vino').flush(pagina([]));
  });

  afterEach(() => {
    http.verify();
    jest.restoreAllMocks();
  });

  function responder() {
    http.expectOne(r => r.url === '/api/barricas').flush(pagina(RECIPIENTES));
    http.expectOne(r => r.url === '/api/vinos').flush(pagina([{ id: 7, nombre: 'Crianza' }, { id: 8, nombre: 'Blanco' }]));
    http.expectOne(r => r.url === '/api/operaciones').flush(pagina([]));
    http.expectOne(r => r.url === '/api/productos-enologicos').flush(pagina(PRODUCTOS));
    harness.detectChanges();
  }

  it('el origen de la URL queda elegido y los destinos excluyen origen, otro vino y recipientes llenos', () => {
    expect(componente.origen()?.nombre).toBe('A');
    expect(componente.posiblesDestinos(0).map(r => r.nombre)).toEqual(['B', 'C']);
  });

  it('el resumen avisa si sale más vino del que hay', () => {
    componente.destinos.set([{ barricaId: 2, litros: 200 }]);
    componente.merma = 30;
    componente.tocar();
    harness.detectChanges();

    expect(componente.saca()).toBe(230);
    expect(texto()).toContain('no hay tanto vino');
  });

  it('trasiega a dos destinos con merma y recarga', async () => {
    componente.destinos.set([{ barricaId: 2, litros: 150 }, { barricaId: 3, litros: 72 }]);
    componente.merma = 3;
    componente.tocar();
    await componente.trasegar();

    const peticion = http.expectOne({ method: 'POST', url: '/api/operaciones/trasiego' });
    expect(peticion.request.body).toEqual({
      barricaOrigenId: 1, destinos: [{ barricaId: 2, litros: 150 }, { barricaId: 3, litros: 72 }],
      mermaLitros: 3, observaciones: null,
    });
    peticion.flush({ id: 9 });
    responder();

    expect(texto()).toContain('Trasiego hecho (operación #9)');
    expect(componente.origen()).toBeNull();
  });

  it('muestra el motivo si el backend lo rechaza', async () => {
    componente.destinos.set([{ barricaId: 2, litros: 10 }]);
    await componente.trasegar();
    http.expectOne('/api/operaciones/trasiego').flush(
      { detail: "La barrica 'B' contiene otro vino" }, { status: 409, statusText: 'Conflict' });
    harness.detectChanges();

    expect(texto()).toContain("La barrica 'B' contiene otro vino");
  });

  it('relleno: solo recipientes del mismo vino con vino, y "Completar hasta arriba" pone lo que falta', async () => {
    componente.elegirModo('RELLENO');
    componente.elegirOrigen(3);
    expect(componente.posiblesDestinos(0)).toEqual([]);  // A y la llena del mismo vino no tienen sitio
    componente.recipientes.update(rs => rs.map(r => r.id === 1 ? { ...r, cantidad: 220 } : r));
    expect(componente.posiblesDestinos(0).map(r => r.nombre)).toEqual(['A']);
    componente.destinos.set([{ barricaId: 1, litros: null }]);
    componente.completarHastaArriba();
    expect(componente.destinos()[0].litros).toBe(5);

    await componente.trasegar();
    const peticion = http.expectOne({ method: 'POST', url: '/api/operaciones/relleno' });
    expect(peticion.request.body).toEqual({ barricaOrigenId: 3, destinos: [{ barricaId: 1, litros: 5 }], observaciones: null });
    peticion.flush({ id: 10 });
    responder();
    expect(texto()).toContain('Relleno hecho (operación #10)');
  });

  it('merma desde el escáner: ?accion=merma&origen= envía los litros perdidos', async () => {
    // Misma ruta con otros parámetros reutilizaría el componente: se sale y se vuelve, como al llegar del escáner.
    await harness.navigateByUrl('/fuera');
    componente = await harness.navigateByUrl('/operaciones?accion=merma&origen=3', OperacionComponent);
    responder();
    expect(componente.modo()).toBe('MERMA');
    expect(componente.origen()?.nombre).toBe('C');
    componente.merma = 1.5;
    componente.observaciones = 'Evaporación';
    await componente.trasegar();

    const peticion = http.expectOne({ method: 'POST', url: '/api/operaciones/merma' });
    expect(peticion.request.body).toEqual({ barricaId: 3, litros: 1.5, observaciones: 'Evaporación' });
    peticion.flush({ id: 11 });
    responder();
    expect(texto()).toContain('Merma apuntada (operación #11)');
  });

  it('coupage: calcula los porcentajes en vivo y envía el vino nuevo con orígenes y destinos', async () => {
    componente.elegirModo('COUPAGE');
    componente.coupageOrigenes.set([{ barricaId: 1, litros: 120 }, { barricaId: 4, litros: 80 }]);
    componente.coupageDestinos.set([{ barricaId: 2, litros: null }]);
    componente.nuevoNombre = 'Mezcla';
    componente.tocar();
    expect(componente.mezcla()).toEqual([{ vinoId: 7, litros: 120, porcentaje: 60 }, { vinoId: 8, litros: 80, porcentaje: 40 }]);
    expect(componente.cuadraCoupage()).toBe(false);
    componente.todoAlDestino();
    expect(componente.cuadraCoupage()).toBe(true);
    // Destinos: vacíos (ni con otro vino ni los ya usados como origen).
    expect(componente.posiblesDestinosCoupage(0).map(r => r.nombre)).toEqual(['B']);

    await componente.mezclar();
    const peticion = http.expectOne({ method: 'POST', url: '/api/operaciones/coupage' });
    expect(peticion.request.body).toEqual({
      vino: { nombre: 'Mezcla', tipoVinoId: null },
      origenes: [{ barricaId: 1, litros: 120 }, { barricaId: 4, litros: 80 }],
      destinos: [{ barricaId: 2, litros: 200 }], observaciones: null,
    });
    peticion.flush({ id: 12 });
    responder();
    expect(texto()).toContain('Coupage hecho (operación #12)');
  });

  it('tratamiento: calcula el producto por recipiente (kg con dosis en g/hL), marca caducados y envía los ids', async () => {
    componente.elegirModo('TRATAMIENTO');
    expect(componente.caducado(PRODUCTOS[2])).toBe(true);
    componente.productoId = 21;
    componente.dosis = 40;
    componente.alternar(1);
    componente.alternar(3);
    componente.tocar();
    // 225 L × 40 g/hL = 90 g = 0,09 kg; 100 L → 0,04 kg
    expect(componente.dosisPara(RECIPIENTES[0])).toBe(0.09);
    expect(componente.totalTratamiento()).toBe(0.13);
    expect(componente.base()).toBe('g');

    await componente.tratar();
    const peticion = http.expectOne({ method: 'POST', url: '/api/operaciones/tratamiento' });
    expect(peticion.request.body).toEqual({ barricaIds: [1, 3], productoEnologicoId: 21, dosis: 40, observaciones: null });
    peticion.flush([{ id: 30 }, { id: 31 }]);
    responder();
    expect(texto()).toContain('Tratamiento hecho (operación #30)');
  });

  it('tratamiento: solo ofrece barricas y depósitos con vino, no tinas', () => {
    componente.elegirModo('TRATAMIENTO');
    expect(componente.tratables().map(r => r.id)).toEqual([1, 3, 4]);
    componente.marcarTodos(true);
    expect([...componente.tratados()]).toEqual([1, 3, 4]);
  });
});
