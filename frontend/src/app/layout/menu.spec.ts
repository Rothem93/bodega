import { GRUPOS_MENU, gruposVisibles, tituloDeRuta } from './menu';
import { routes } from '../app.routes';

describe('menú', () => {
  const rutasMenu = GRUPOS_MENU.flatMap(g => g.items).map(i => i.ruta);

  it('cada entrada apunta a una ruta de la aplicación', () => {
    const hijas = routes.find(r => r.path === '')?.children?.map(r => '/' + r.path) ?? [];
    expect(rutasMenu.filter(r => !hijas.includes(r))).toEqual([]);
  });

  it('no repite rutas', () => {
    expect(new Set(rutasMenu).size).toBe(rutasMenu.length);
  });

  it('el operario no ve las pantallas que solo sirven para cambiar datos; el administrador sí', () => {
    const rutas = (esAdmin: boolean) => gruposVisibles(GRUPOS_MENU, esAdmin).flatMap(g => g.items).map(i => i.ruta);
    for (const ruta of ['/usuarios', '/embotellar', '/codigos']) {
      expect(rutas(false)).not.toContain(ruta);
      expect(rutas(true)).toContain(ruta);
    }
    expect(rutas(false)).toContain('/recepcion');
  });

  it('quita los grupos que se quedan vacíos', () => {
    const grupos = [{ titulo: 'Admin', items: [{ ruta: '/usuarios', texto: 'Usuarios', soloAdmin: true }] }];
    expect(gruposVisibles(grupos, false)).toEqual([]);
  });

  it.each([
    ['/panel', 'Inicio'],
    ['/tareas?estado=ERROR', 'Tareas'],
    ['/vinos?editar=3', 'Vinos'],
    ['/movimientos#x', 'Movimientos de stock'],
    ['/cuenta', 'Mi cuenta'],
    ['/desconocida', 'Bodega']
  ])('título de %s es %s', (url, titulo) => {
    expect(tituloDeRuta(url)).toBe(titulo);
  });
});
