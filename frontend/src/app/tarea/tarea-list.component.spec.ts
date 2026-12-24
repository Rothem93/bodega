import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting, TestRequest } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { TareaListComponent, fechaLocal, lunes } from './tarea-list.component';
import { ConfirmacionService } from '../shared/confirmacion.service';

const pagina = <T>(content: T[]) => ({ content, totalElements: content.length, totalPages: 1, number: 0, size: 20 });
const BARRICAS = [{ id: 1, nombre: 'Barrica A', capacidad: 225, cantidad: 0, vinoId: null }];
const VINOS = [{ id: 7, nombre: 'Rioja Crianza' }];
const PENDIENTE = {
  id: 5, tipo: 'LLENADO', estado: 'PENDIENTE', fechaProgramada: '2027-02-01T09:00:00', fechaEjecucion: null,
  barricaId: 1, vinoId: 7, litros: 150, cantidadBotellas: null, litrosPorBotella: null,
  observaciones: null, errorDetalle: null
};

describe('TareaListComponent', () => {
  beforeEach(() => localStorage.setItem('bodega_usuario', JSON.stringify({ username: 'admin', nombre: null, rol: 'ADMIN' })));
  afterEach(() => localStorage.clear());
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let componente: TareaListComponent;

  /** Abre la pantalla en {@code url} y responde a las cargas iniciales; devuelve la petición del listado. */
  async function abrir(url: string, tareas: unknown[] = [], reglas: unknown[] = []): Promise<TestRequest> {
    harness = await RouterTestingHarness.create();
    componente = await harness.navigateByUrl(url, TareaListComponent);
    const listado = http.expectOne(r => r.url === '/api/tareas');
    listado.flush(pagina(tareas));
    http.match(r => r.url === '/api/barricas').forEach(r => r.flush(pagina(BARRICAS)));
    http.expectOne(r => r.url === '/api/vinos').flush(pagina(VINOS));
    http.expectOne('/api/tareas/recurrentes').flush(reglas);
    harness.detectChanges();
    return listado;
  }

  const texto = () => (harness.routeNativeElement as HTMLElement).textContent ?? '';
  const select = (nombre: string) =>
    (harness.routeNativeElement as HTMLElement).querySelector(`select[name=${nombre}]`) as HTMLSelectElement | null;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(), provideHttpClientTesting(),
        provideRouter([{ path: 'tareas', component: TareaListComponent }])
      ]
    });
    http = TestBed.inject(HttpTestingController);
    jest.spyOn(TestBed.inject(ConfirmacionService), 'pedir').mockResolvedValue(true);
  });

  afterEach(() => {
    http.verify();
    jest.restoreAllMocks();
  });

  it('?estado=ERROR abre el listado ya filtrado', async () => {
    const listado = await abrir('/tareas?estado=ERROR');
    expect(listado.request.params.get('estado')).toBe('ERROR');
    expect(componente.estado).toBe('ERROR');
  });

  describe('formulario según el tipo', () => {
    beforeEach(async () => {
      await abrir('/tareas');
      componente.openForm();
      http.match(r => r.url === '/api/barricas').forEach(r => r.flush(pagina(BARRICAS)));
      harness.detectChanges();
    });

    it('LLENADO pide barrica y vino; los litros son opcionales', () => {
      expect(select('barricaId')).not.toBeNull();
      expect(select('vinoId')).not.toBeNull();
      expect(componente.puedeGuardar()).toBe(false);

      componente.form.barricaId = 1;
      expect(componente.puedeGuardar()).toBe(false);
      componente.form.vinoId = 7;
      expect(componente.puedeGuardar()).toBe(true);
    });

    it('al pasar de LLENADO a VACIADO se quitan vino y litros, que el backend rechaza', () => {
      componente.form = { ...componente.form, barricaId: 1, vinoId: 7, litros: 50 };
      componente.form.tipo = 'VACIADO';
      componente.cambiarTipo();
      harness.detectChanges();

      expect(componente.form.vinoId).toBeNull();
      expect(componente.form.litros).toBeNull();
      expect(select('vinoId')).toBeNull();
      expect(componente.puedeGuardar()).toBe(true);
    });

    it('EMBOTELLADO remite al asistente en vez de pedir los datos', () => {
      componente.form.tipo = 'EMBOTELLADO';
      componente.cambiarTipo();
      harness.detectChanges();

      expect(select('barricaId')).toBeNull();
      expect(texto()).toContain('Ir al asistente de embotellado');
    });

    it('muestra en el formulario los errores de validación del backend', () => {
      componente.form = { ...componente.form, barricaId: 1, vinoId: 7 };
      componente.guardar();
      http.expectOne(r => r.method === 'POST' && r.url === '/api/tareas').flush(
        { detail: 'Error de validación', errores: ['vinoId: es obligatorio en tareas de tipo LLENADO'] },
        { status: 400, statusText: 'Bad Request' });
      harness.detectChanges();

      expect(componente.showForm()).toBe(true);
      expect(texto()).toContain('vinoId: es obligatorio en tareas de tipo LLENADO');
    });
  });

  it('una ejecución que acaba en ERROR muestra el motivo y lo mantiene tras recargar', async () => {
    await abrir('/tareas', [PENDIENTE]);

    await componente.ejecutar(PENDIENTE as never);
    http.expectOne('/api/tareas/5/ejecutar').flush({
      ...PENDIENTE, estado: 'ERROR', errorDetalle: 'La cantidad a llenar (150.000) excede la capacidad de la barrica (100.000)'
    });
    http.expectOne(r => r.url === '/api/tareas').flush(pagina([]));
    http.match(r => r.url === '/api/barricas').forEach(r => r.flush(pagina(BARRICAS)));
    harness.detectChanges();

    expect(componente.errorListado()).toBe(
      'La tarea ha fallado: La cantidad a llenar (150.000) excede la capacidad de la barrica (100.000)');
    expect(componente.aviso()).toBeNull();
  });

  it('solo las pendientes tienen "Ejecutar ahora", "Editar" y "Cancelar"', async () => {
    await abrir('/tareas', [PENDIENTE, { ...PENDIENTE, id: 6, estado: 'COMPLETADA' }]);
    const filas = Array.from((harness.routeNativeElement as HTMLElement).querySelectorAll('tbody tr'));

    expect(filas[0].textContent).toContain('Ejecutar ahora');
    expect(filas[0].textContent).toContain('Editar');
    expect(filas[1].textContent).not.toContain('Ejecutar ahora');
    expect(filas[1].textContent).not.toContain('Editar');
    expect(filas[1].textContent).not.toContain('Cancelar');
  });

  it('editar rellena el formulario con la tarea y la guarda con PUT', async () => {
    await abrir('/tareas', [PENDIENTE]);
    componente.editar(PENDIENTE as never);
    http.expectOne(r => r.url === '/api/barricas').flush(pagina(BARRICAS));
    harness.detectChanges();
    expect(texto()).toContain('Editar tarea');
    expect(texto()).not.toContain('Repetir');
    expect(componente.form).toMatchObject({ tipo: 'LLENADO', fechaProgramada: '2027-02-01T09:00', barricaId: 1, vinoId: 7, litros: 150 });
    expect(componente.tiposForm().map(t => t.valor)).not.toContain('EMBOTELLADO');

    componente.form.fechaProgramada = '2027-02-05T10:30';
    componente.guardar();
    const peticion = http.expectOne({ method: 'PUT', url: '/api/tareas/5' });
    expect(peticion.request.body).toMatchObject({ tipo: 'LLENADO', fechaProgramada: '2027-02-05T10:30', litros: 150 });
    peticion.flush({ ...PENDIENTE, fechaProgramada: '2027-02-05T10:30:00' });
    http.expectOne(r => r.url === '/api/tareas').flush(pagina([]));
    expect(componente.showForm()).toBe(false);
    expect(componente.aviso()).toContain('Tarea cambiada: llenado');
  });

  it('editar un embotellado cambia fecha y botellas y conserva sus materiales; el 409 se ve en el formulario', async () => {
    const embotellado = { ...PENDIENTE, tipo: 'EMBOTELLADO', litros: null, cantidadBotellas: 100, litrosPorBotella: 0.75,
      corchoId: 1, canulaId: 2, etiquetaDelanteraId: 3, etiquetaTraseraId: 4 };
    await abrir('/tareas', [embotellado]);
    componente.editar(embotellado as never);
    http.expectOne(r => r.url === '/api/barricas').flush(pagina(BARRICAS));
    harness.detectChanges();
    expect(texto()).not.toContain('Ir al asistente');
    expect(select('barricaId')).toBeNull();

    componente.form.cantidadBotellas = 80;
    componente.guardar();
    const peticion = http.expectOne({ method: 'PUT', url: '/api/tareas/5' });
    expect(peticion.request.body).toMatchObject({ cantidadBotellas: 80, litrosPorBotella: 0.75, barricaId: 1, vinoId: 7,
      corchoId: 1, canulaId: 2, etiquetaDelanteraId: 3, etiquetaTraseraId: 4 });
    peticion.flush({ detail: 'Solo se pueden editar tareas pendientes (estado actual: COMPLETADA)' }, { status: 409, statusText: 'Conflict' });
    harness.detectChanges();
    expect(componente.showForm()).toBe(true);
    expect(texto()).toContain('Solo se pueden editar tareas pendientes');
  });

  it('"Repetir" crea una regla con la tarea como plantilla y lista las reglas', async () => {
    await abrir('/tareas');
    componente.openForm();
    http.expectOne(r => r.url === '/api/barricas').flush(pagina(BARRICAS));
    componente.form = { ...componente.form, tipo: 'QUIMICOS_CONTROLES', fechaProgramada: '2027-01-04T09:00', barricaId: 1 };
    componente.repetir = true;
    componente.cadaN = 2;
    componente.unidad = 'SEMANAS';
    componente.guardar();

    const peticion = http.expectOne(r => r.method === 'POST' && r.url === '/api/tareas/recurrentes');
    expect(peticion.request.body).toEqual({
      tarea: expect.objectContaining({ tipo: 'QUIMICOS_CONTROLES', barricaId: 1, fechaProgramada: '2027-01-04T09:00' }),
      cadaN: 2, unidad: 'SEMANAS', hasta: null,
    });
    peticion.flush({ id: 3 });
    http.expectOne(r => r.url === '/api/tareas').flush(pagina([]));
    http.expectOne('/api/tareas/recurrentes').flush([{
      id: 3, tipo: 'QUIMICOS_CONTROLES', barricaId: 1, barricaDestinoId: null, vinoId: null, litros: null, observaciones: null,
      cadaN: 2, unidad: 'SEMANAS', proxima: '2027-01-18T09:00:00', hasta: null, activa: true,
    }]);
    harness.detectChanges();

    expect(componente.aviso()).toContain('se repetirá cada 2 semanas');
    expect(texto()).toContain('Tareas que se repiten');
    expect(texto()).toContain('Cada 2 semanas');
  });

  it('el calendario mensual pide las tareas de las semanas visibles y las pone en su día', async () => {
    await abrir('/tareas');
    componente.referencia.set(new Date(2027, 1, 10)); // febrero de 2027
    componente.elegirVista('MES');

    const peticion = http.expectOne(r => r.url === '/api/tareas');
    // Febrero de 2027 empieza en lunes y acaba en domingo: cuatro semanas justas.
    expect(peticion.request.params.get('desde')).toBe('2027-02-01');
    expect(peticion.request.params.get('hasta')).toBe('2027-02-28');
    peticion.flush(pagina([PENDIENTE]));
    harness.detectChanges();

    const semanas = componente.semanas();
    expect(semanas).toHaveLength(4);
    expect(semanas[0][0].tareas.map(t => t.id)).toEqual([5]);
    expect(texto()).toContain('09:00 Llenado');
  });

  it('lunes y fechaLocal usan la hora local', () => {
    expect(fechaLocal(lunes(new Date(2026, 11, 20)))).toBe('2026-12-14');
  });
});
