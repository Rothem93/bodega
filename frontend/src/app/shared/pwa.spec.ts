import { SwUpdate, UnrecoverableStateEvent, VersionEvent } from '@angular/service-worker';
import { Subject } from 'rxjs';
import { avisarActualizaciones, swActivo } from './pwa';

function swUpdateFalso(isEnabled = true) {
  const versionUpdates = new Subject<VersionEvent>();
  const unrecoverable = new Subject<UnrecoverableStateEvent>();
  return { updates: { isEnabled, versionUpdates, unrecoverable } as unknown as SwUpdate, versionUpdates, unrecoverable };
}

const versionLista = {
  type: 'VERSION_READY',
  currentVersion: { hash: 'a' },
  latestVersion: { hash: 'b' }
} as VersionEvent;

describe('swActivo', () => {
  it('en los tests (modo desarrollo) no registra el worker', () => {
    expect(swActivo()).toBe(false);
  });
});

describe('avisarActualizaciones', () => {
  afterEach(() => jest.restoreAllMocks());

  it('con versión nueva pregunta y recarga si se acepta', async () => {
    const { updates, versionUpdates } = swUpdateFalso();
    const recargar = jest.fn();
    const confirmar = jest.fn().mockResolvedValue(true);

    avisarActualizaciones(updates, confirmar, recargar);
    versionUpdates.next({ type: 'VERSION_DETECTED', version: { hash: 'b' } } as VersionEvent);
    expect(confirmar).not.toHaveBeenCalled();

    versionUpdates.next(versionLista);
    await Promise.resolve();
    expect(confirmar).toHaveBeenCalledTimes(1);
    expect(recargar).toHaveBeenCalledTimes(1);
  });

  it('si se rechaza el aviso no recarga', async () => {
    const { updates, versionUpdates } = swUpdateFalso();
    const recargar = jest.fn();
    const confirmar = jest.fn().mockResolvedValue(false);

    avisarActualizaciones(updates, confirmar, recargar);
    versionUpdates.next(versionLista);
    await Promise.resolve();

    expect(recargar).not.toHaveBeenCalled();
  });

  it('con la caché del worker inservible recarga sin preguntar', () => {
    const { updates, unrecoverable } = swUpdateFalso();
    const recargar = jest.fn();
    const confirmar = jest.fn();

    avisarActualizaciones(updates, confirmar, recargar);
    unrecoverable.next({ type: 'UNRECOVERABLE_STATE', reason: 'x' });

    expect(recargar).toHaveBeenCalledTimes(1);
    expect(confirmar).not.toHaveBeenCalled();
  });

  it('sin service worker no se suscribe a nada', () => {
    const { updates, versionUpdates } = swUpdateFalso(false);
    const recargar = jest.fn();

    avisarActualizaciones(updates, jest.fn(), recargar);
    versionUpdates.next(versionLista);

    expect(versionUpdates.observed).toBe(false);
    expect(recargar).not.toHaveBeenCalled();
  });
});
