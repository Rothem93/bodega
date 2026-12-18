import { routes } from '../../app.routes';
import { pasosVisibles, RECORRIDO_GENERAL, RECORRIDOS, recorridoDeRuta } from './recorridos';

describe('recorridos', () => {
  it('cada recorrido de pantalla corresponde a una ruta de la aplicación', () => {
    const rutas = (routes.find(r => r.path === '')?.children ?? []).map(r => r.path);
    for (const r of RECORRIDOS.filter(r => r !== RECORRIDO_GENERAL)) {
      expect(rutas).toContain(r.ruta);
    }
  });

  it('elige el recorrido por la ruta, sin query ni subrutas, y si no hay usa el general', () => {
    expect(recorridoDeRuta('/tareas?estado=ERROR').ruta).toBe('tareas');
    expect(recorridoDeRuta('/operaciones/algo').ruta).toBe('operaciones');
    expect(recorridoDeRuta('/corchos').ruta).toBe('general');
  });

  it('usa el primer elemento visible, salta los pasos sin elemento y respeta soloAdmin', () => {
    const lateral = document.createElement('nav');
    const mas = document.createElement('button');
    const elementos: Record<string, Element> = { 'menu-lateral': lateral, 'tab-mas': mas };
    const visibles = new Set<Element>([mas]);
    const buscar = (clave: string) => elementos[clave] ?? null;

    const pasos = pasosVisibles(RECORRIDO_GENERAL, false, buscar, el => visibles.has(el));
    expect(pasos[0].titulo).toBe('Bienvenido a Bodega');
    expect(pasos[0].elemento).toBeUndefined();
    expect(pasos.find(p => p.titulo === 'Todas las secciones')?.elemento).toBe(mas);
    expect(pasos.find(p => p.titulo === 'Escanear un código')).toBeUndefined();

    const analisis = RECORRIDOS.find(r => r.ruta === 'analisis')!;
    const todo = () => document.body;
    expect(pasosVisibles(analisis, false, todo, () => true).map(p => p.titulo)).not.toContain('Rangos de referencia');
    expect(pasosVisibles(analisis, true, todo, () => true).map(p => p.titulo)).toContain('Rangos de referencia');
  });
});
