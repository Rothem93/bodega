/** Secciones del menú, agrupadas por uso. La barra lateral y el panel "Más" del móvil salen de aquí. */
export interface ItemMenu {
  ruta: string;
  texto: string;
  /** Solo para administradores (comodidad de interfaz: el backend lo impide igualmente con 403). */
  soloAdmin?: boolean;
}

export interface GrupoMenu {
  titulo: string;
  items: ItemMenu[];
}

export const GRUPOS_MENU: GrupoMenu[] = [
  {
    titulo: 'Día a día',
    items: [
      { ruta: '/panel', texto: 'Inicio' },
      { ruta: '/scanner', texto: 'Escanear' },
      { ruta: '/recepcion', texto: 'Recepción' },
      { ruta: '/operaciones', texto: 'Operaciones' },
      { ruta: '/embotellar', texto: 'Embotellar', soloAdmin: true },
      { ruta: '/ventas', texto: 'Ventas' },
      { ruta: '/tareas', texto: 'Tareas' }
    ]
  },
  {
    titulo: 'Bodega',
    items: [
      { ruta: '/vinos', texto: 'Vinos' },
      { ruta: '/lotes', texto: 'Lotes' },
      { ruta: '/barricas', texto: 'Recipientes' },
      { ruta: '/analisis', texto: 'Análisis' },
      { ruta: '/botellas', texto: 'Botellas' }
    ]
  },
  {
    titulo: 'Materiales',
    items: [
      { ruta: '/corchos', texto: 'Corchos' },
      { ruta: '/canulas', texto: 'Cánulas' },
      { ruta: '/etiquetas', texto: 'Etiquetas' },
      { ruta: '/productos-enologicos', texto: 'Productos enológicos' },
      { ruta: '/materiales-auxiliares', texto: 'Materiales auxiliares' }
    ]
  },
  {
    titulo: 'Control',
    items: [
      { ruta: '/trazabilidad', texto: 'Trazabilidad' },
      { ruta: '/movimientos', texto: 'Movimientos de stock' },
      { ruta: '/codigos', texto: 'Imprimir códigos', soloAdmin: true },
      { ruta: '/exportar', texto: 'Exportar datos' }
    ]
  },
  {
    titulo: 'Configuración',
    items: [
      { ruta: '/catalogo', texto: 'Catálogo' },
      { ruta: '/usuarios', texto: 'Usuarios', soloAdmin: true }
    ]
  }
];

/** Grupos con lo que puede ver el usuario; un grupo que se queda vacío desaparece. */
export function gruposVisibles(grupos: GrupoMenu[], esAdmin: boolean): GrupoMenu[] {
  return grupos
    .map(g => ({ ...g, items: g.items.filter(i => esAdmin || !i.soloAdmin) }))
    .filter(g => g.items.length > 0);
}

const OTROS_TITULOS: Record<string, string> = { '/cuenta': 'Mi cuenta' };

/** Título de la barra superior del móvil para una URL (ignora query params y fragmento). */
export function tituloDeRuta(url: string): string {
  const ruta = '/' + (url.split(/[?#]/)[0].split('/')[1] ?? '');
  const item = GRUPOS_MENU.flatMap(g => g.items).find(i => i.ruta === ruta);
  return item?.texto ?? OTROS_TITULOS[ruta] ?? 'Bodega';
}
