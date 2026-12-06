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

  it('con versión nueva pregunta y recarga si se acepta', () => {
    const { updates, versionUpdates } = swUpdateFalso();
    const recargar = jest.fn();
    jest.spyOn(window, 'confirm').mockReturnValue(true);

    avisarActualizaciones(updates, recargar);
    versionUpdates.next({ type: 'VERSION_DETECTED', version: { hash: 'b' } } as VersionEvent);
    expect(window.confirm).not.toHaveBeenCalled();

    versionUpdates.next(versionLista);
    expect(window.confirm).toHaveBeenCalledTimes(1);
    expect(recargar).toHaveBeenCalledTimes(1);
  });

  it('si se rechaza el aviso no recarga', () => {
    const { updates, versionUpdates } = swUpdateFalso();
    const recargar = jest.fn();
    jest.spyOn(window, 'confirm').mockReturnValue(false);

    avisarActualizaciones(updates, recargar);
    versionUpdates.next(versionLista);

    expect(recargar).not.toHaveBeenCalled();
  });

  it('con la caché del worker inservible recarga sin preguntar', () => {
    const { updates, unrecoverable } = swUpdateFalso();
    const recargar = jest.fn();
    jest.spyOn(window, 'confirm');

    avisarActualizaciones(updates, recargar);
    unrecoverable.next({ type: 'UNRECOVERABLE_STATE', reason: 'x' });

    expect(recargar).toHaveBeenCalledTimes(1);
    expect(window.confirm).not.toHaveBeenCalled();
  });

  it('sin service worker no se suscribe a nada', () => {
    const { updates, versionUpdates } = swUpdateFalso(false);
    const recargar = jest.fn();

    avisarActualizaciones(updates, recargar);
    versionUpdates.next(versionLista);

    expect(versionUpdates.observed).toBe(false);
    expect(recargar).not.toHaveBeenCalled();
  });
});
