import { TestBed } from '@angular/core/testing';
import { ConfirmacionComponent } from './confirmacion.component';
import { ConfirmacionService } from './confirmacion.service';

describe('ConfirmacionComponent', () => {
  let servicio: ConfirmacionService;
  let raiz: HTMLElement;
  let detectar: () => void;

  beforeEach(() => {
    const fixture = TestBed.createComponent(ConfirmacionComponent);
    servicio = TestBed.inject(ConfirmacionService);
    raiz = fixture.nativeElement;
    detectar = () => fixture.detectChanges();
    detectar();
  });

  const dialogo = () => raiz.querySelector('dialog') as HTMLDialogElement | null;
  const boton = (texto: string) =>
    Array.from(raiz.querySelectorAll('button')).find(b => b.textContent?.trim() === texto) as HTMLButtonElement;

  it('sin petición no pinta nada', () => {
    expect(dialogo()).toBeNull();
  });

  it('muestra el mensaje en un alertdialog abierto, con el foco inicial en Cancelar', () => {
    servicio.pedir('¿Eliminar el corcho «Natural»?', { aceptar: 'Eliminar', peligro: true });
    detectar();

    expect(dialogo()?.hasAttribute('open')).toBe(true);
    expect(dialogo()?.getAttribute('role')).toBe('alertdialog');
    expect(dialogo()?.textContent).toContain('¿Eliminar el corcho «Natural»?');
    expect(boton('Cancelar').hasAttribute('autofocus')).toBe(true);
    expect(boton('Eliminar').classList).toContain('btn-danger');
  });

  it('aceptar resuelve true y cierra', async () => {
    const respuesta = servicio.pedir('¿Seguro?', { aceptar: 'Eliminar' });
    detectar();
    boton('Eliminar').click();
    detectar();

    await expect(respuesta).resolves.toBe(true);
    expect(dialogo()).toBeNull();
  });

  it('cancelar resuelve false', async () => {
    const respuesta = servicio.pedir('¿Seguro?');
    detectar();
    boton('Cancelar').click();

    await expect(respuesta).resolves.toBe(false);
  });

  it('cerrar el diálogo (Esc, gesto atrás) cuenta como cancelar', async () => {
    const respuesta = servicio.pedir('¿Seguro?');
    detectar();
    dialogo()!.dispatchEvent(new Event('close'));

    await expect(respuesta).resolves.toBe(false);
  });

  it('una petición nueva responde "no" a la pendiente', async () => {
    const primera = servicio.pedir('Primera');
    servicio.pedir('Segunda');
    detectar();

    await expect(primera).resolves.toBe(false);
    expect(dialogo()?.textContent).toContain('Segunda');
  });

  it('un aviso tiene un solo botón', async () => {
    const aviso = servicio.avisar('No se encontró el elemento #3.');
    detectar();

    expect(raiz.querySelectorAll('button').length).toBe(1);
    boton('Aceptar').click();
    await expect(aviso).resolves.toBeUndefined();
  });
});
