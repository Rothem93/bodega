/**
 * Recorridos guiados por la aplicación. Cada paso apunta a un elemento marcado con `data-guia="clave"`;
 * si lleva varias claves se usa la primera que se vea (barra lateral en escritorio, barra inferior en móvil).
 * Sin claves, o si ninguna se ve, el paso sale centrado (solo si `siempre`) o se salta.
 */
export interface PasoGuia {
  titulo: string;
  texto: string;
  claves?: string[];
  /** Mostrar el paso centrado aunque su elemento no esté en pantalla. */
  siempre?: boolean;
  soloAdmin?: boolean;
}

export interface Recorrido {
  /** Ruta de la pantalla (sin barra inicial) o 'general'. */
  ruta: string;
  nombre: string;
  pasos: PasoGuia[];
}

export const RECORRIDO_GENERAL: Recorrido = {
  ruta: 'general',
  nombre: 'Recorrido general',
  pasos: [
    {
      titulo: 'Bienvenido a Bodega',
      texto: 'Aquí llevas el inventario, los recipientes y su vino, las operaciones, los análisis, el embotellado y las ventas. En un minuto te enseñamos lo principal. Puedes salir cuando quieras con Esc.',
      siempre: true,
    },
    {
      titulo: 'Escanear un código',
      texto: 'Casi todo lleva código de barras: recipientes, botellas, corchos, productos… Escanéalo con la cámara y la aplicación te lleva a su ficha con las acciones más habituales.',
      claves: ['panel-escanear', 'tab-escanear'],
    },
    {
      titulo: 'Escribir un código a mano',
      texto: 'Si no tienes la cámara a mano, escribe aquí el código (o usa un lector de códigos USB, que escribe y pulsa Enter por ti).',
      claves: ['panel-codigo'],
    },
    {
      titulo: 'Alertas del día',
      texto: 'El panel de inicio reúne lo que requiere atención: tareas pendientes o con error, stock bajo, productos caducados, análisis fuera de rango y vinos que han cumplido su crianza.',
      claves: ['panel-alertas'],
    },
    {
      titulo: 'Todas las secciones',
      texto: 'El menú agrupa las pantallas: Día a día (tareas, operaciones, embotellado, ventas), Bodega (recipientes, vinos, lotes, análisis), Materiales, Control (movimientos, trazabilidad, exportar) y Configuración.',
      claves: ['menu-lateral', 'tab-mas'],
    },
    {
      titulo: 'Accesos rápidos',
      texto: 'Abajo tienes siempre a mano lo que más usas. "Más" abre el resto de secciones.',
      claves: ['tabbar'],
    },
    {
      titulo: 'Guía de cada pantalla',
      texto: 'Pulsa "Guía" en cualquier pantalla para ver un recorrido de lo que puedes hacer en ella.',
      claves: ['boton-guia-lateral', 'boton-guia-movil'],
    },
    {
      titulo: 'Tu cuenta',
      texto: 'Desde aquí cambias tu contraseña. Lo que puedes hacer depende de tu rol: el operario recibe materiales y consulta el resto; el administrador lo hace todo.',
      claves: ['cuenta-lateral', 'cuenta-movil'],
    },
  ],
};

export const RECORRIDOS: Recorrido[] = [
  RECORRIDO_GENERAL,
  {
    ruta: 'scanner',
    nombre: 'Escáner',
    pasos: [
      { titulo: 'Abrir la cámara', texto: 'Enfoca el código de barras y la aplicación lo reconoce sola. La primera vez el navegador te pedirá permiso para usar la cámara.', claves: ['scanner-camara'] },
      { titulo: 'Código manual', texto: 'También puedes escribir el código o leerlo con un lector USB. Al encontrarlo verás qué es y lo que puedes hacer con ello.', claves: ['scanner-manual'] },
    ],
  },
  {
    ruta: 'recepcion',
    nombre: 'Recepción de materiales',
    pasos: [
      { titulo: 'Albarán o proveedor', texto: 'Escríbelo una vez y se apunta en todos los paquetes que recibas a continuación.', claves: ['recepcion-referencia'] },
      { titulo: 'Escanea el paquete', texto: 'Si el código ya es de un material, solo tendrás que decir cuánto entra. Si es nuevo, rellenas su ficha; y si el material ya existía sin código, se lo asocias.', claves: ['recepcion-camara'] },
      { titulo: 'Sin cámara', texto: 'Escribe el código o usa un lector USB.', claves: ['recepcion-manual'] },
    ],
  },
  {
    ruta: 'tareas',
    nombre: 'Tareas',
    pasos: [
      { titulo: 'Programar una tarea', texto: 'Llenar, vaciar, trasegar, limpiar, embotellar o hacer controles, para un recipiente y una fecha. Marca "Repetir" para las que se hacen cada cierto tiempo.', claves: ['tareas-nueva'] },
      { titulo: 'Lista o calendario', texto: 'Cambia entre la lista y el calendario del mes o de la semana.', claves: ['tareas-vistas'] },
      { titulo: 'Filtrar por estado', texto: 'Las pendientes se ejecutan solas a su hora. Las de controles esperan a que registres el resultado del análisis. Revisa aquí las que han dado error.', claves: ['tareas-estados'] },
    ],
  },
  {
    ruta: 'operaciones',
    nombre: 'Operaciones',
    pasos: [
      { titulo: 'Elige la operación', texto: 'Trasiego, relleno, merma, coupage o tratamiento con un producto enológico. Debajo verás qué hace cada una.', claves: ['operaciones-modos'] },
      { titulo: 'Historial', texto: 'Cada operación queda apuntada con sus litros, origen y destinos. También aparece en la trazabilidad del recipiente y del vino.', claves: ['operaciones-historial'] },
    ],
  },
  {
    ruta: 'movimientos',
    nombre: 'Movimientos de stock',
    pasos: [
      { titulo: 'Entrada de mercancía', texto: 'Cuando llegan corchos, cánulas, etiquetas o productos, dales entrada aquí para que el stock cuadre.', claves: ['movimientos-entrada'] },
      { titulo: 'Ajuste de inventario', texto: 'Si al contar no coincide, ajusta la cantidad real. Queda apuntado quién y cuándo lo hizo.', claves: ['movimientos-ajuste'] },
      { titulo: 'Historial y filtros', texto: 'Todo cambio de stock queda aquí: embotellados, ventas, operaciones, entradas y ajustes. Filtra por tipo, motivo o fechas.', claves: ['movimientos-filtros'] },
      { titulo: 'Exportar', texto: 'Descarga lo que ves filtrado en un CSV que se abre en Excel.', claves: ['movimientos-exportar'] },
    ],
  },
  {
    ruta: 'analisis',
    nombre: 'Análisis',
    pasos: [
      { titulo: 'Registrar un análisis', texto: 'Apunta los valores del laboratorio para un recipiente. Los que se salgan del rango de referencia se marcan al momento y avisan en el panel.', claves: ['analisis-nuevo'] },
      { titulo: 'Evolución', texto: 'Filtra por recipiente para ver cómo cambia cada parámetro, con la franja del rango de referencia.', claves: ['analisis-filtro'] },
      { titulo: 'Rangos de referencia', texto: 'El administrador fija aquí los límites, generales o por tipo de vino.', claves: ['analisis-rangos'], soloAdmin: true },
    ],
  },
];

export function recorridoDeRuta(url: string): Recorrido {
  const ruta = url.split(/[?#]/)[0].replace(/^\/+/, '').split('/')[0];
  return RECORRIDOS.find(r => r.ruta === ruta) ?? RECORRIDO_GENERAL;
}

export interface PasoVisible extends PasoGuia {
  elemento?: Element;
}

/** Pasos que se pueden enseñar ahora: con su elemento visible, o centrados si `siempre`. */
export function pasosVisibles(recorrido: Recorrido, esAdmin: boolean, buscar: (clave: string) => Element | null,
                              esVisible: (el: Element) => boolean): PasoVisible[] {
  const pasos: PasoVisible[] = [];
  for (const paso of recorrido.pasos) {
    if (paso.soloAdmin && !esAdmin) continue;
    const elemento = (paso.claves ?? []).map(buscar).find((el): el is Element => !!el && esVisible(el));
    if (elemento) pasos.push({ ...paso, elemento });
    else if (paso.siempre || !paso.claves?.length) pasos.push({ ...paso });
  }
  return pasos;
}
