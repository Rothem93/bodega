/** Entidades con stock: valor de `TipoStock` en el backend, ruta de su API, su pantalla y cómo se cuentan. */
export type TipoStock = 'BARRICA' | 'BOTELLA' | 'CORCHO' | 'CANULA' | 'ETIQUETA' | 'PRODUCTO_ENOLOGICO' | 'MATERIAL_AUXILIAR';

export interface InfoStock { tipo: TipoStock; nombre: string; api: string; unidad: string; enteros: boolean; admiteEntrada: boolean; }

export const TIPOS_STOCK: InfoStock[] = [
  { tipo: 'CORCHO', nombre: 'Corchos', api: 'corchos', unidad: 'uds.', enteros: true, admiteEntrada: true },
  { tipo: 'CANULA', nombre: 'Cánulas', api: 'canulas', unidad: 'uds.', enteros: true, admiteEntrada: true },
  { tipo: 'ETIQUETA', nombre: 'Etiquetas', api: 'etiquetas', unidad: 'uds.', enteros: true, admiteEntrada: true },
  // Cada producto enológico tiene su unidad (g, kg, ml, l o uds.): ver unidadElemento.
  { tipo: 'PRODUCTO_ENOLOGICO', nombre: 'Productos enológicos', api: 'productos-enologicos', unidad: '', enteros: false, admiteEntrada: true },
  { tipo: 'MATERIAL_AUXILIAR', nombre: 'Materiales auxiliares', api: 'materiales-auxiliares', unidad: 'uds.', enteros: true, admiteEntrada: true },
  { tipo: 'BOTELLA', nombre: 'Botellas', api: 'botellas', unidad: 'botellas', enteros: true, admiteEntrada: true },
  // El vino entra en la barrica con una tarea de llenado; aquí solo se ajusta (merma, recuento).
  { tipo: 'BARRICA', nombre: 'Recipientes', api: 'barricas', unidad: 'L', enteros: false, admiteEntrada: false },
];

/** Unidades de los productos enológicos (`UnidadProducto`): la dosis de un tratamiento va en `base` por hL. */
export const UNIDADES_PRODUCTO = [
  { valor: 'UNIDAD', nombre: 'Unidades', simbolo: 'uds.', base: 'uds.' },
  { valor: 'GRAMO', nombre: 'Gramos', simbolo: 'g', base: 'g' },
  { valor: 'KILOGRAMO', nombre: 'Kilogramos', simbolo: 'kg', base: 'g' },
  { valor: 'MILILITRO', nombre: 'Mililitros', simbolo: 'ml', base: 'ml' },
  { valor: 'LITRO', nombre: 'Litros', simbolo: 'l', base: 'ml' },
] as const;

export function unidadProducto(valor: string | null | undefined) {
  return UNIDADES_PRODUCTO.find(u => u.valor === valor) ?? UNIDADES_PRODUCTO[0];
}

/** Unidad de una ficha con stock: la suya si la tiene (producto enológico), si no la de su tipo. */
export function unidadElemento(tipo: string | null | undefined, elemento?: { unidad?: string | null } | null): string {
  return elemento?.unidad ? unidadProducto(elemento.unidad).simbolo : infoStock(tipo)?.unidad ?? '';
}

export function infoStock(tipo: string | null | undefined): InfoStock | undefined {
  return TIPOS_STOCK.find(t => t.tipo === tipo);
}

/** Materiales que se reciben por paquetes en /recepcion; el operario puede crear su ficha si es nueva. */
export const TIPOS_MATERIAL: TipoStock[] = ['CORCHO', 'CANULA', 'ETIQUETA', 'PRODUCTO_ENOLOGICO', 'MATERIAL_AUXILIAR'];

/** {@code tipo}: el del escaneo (minúsculas) o el de `TipoStock`. */
export function esMaterial(tipo: string | null | undefined): boolean {
  return TIPOS_MATERIAL.includes((tipo ?? '').toUpperCase() as TipoStock);
}

export const MOTIVOS: Record<string, string> = {
  SALDO_INICIAL: 'Saldo inicial', ALTA: 'Alta', EDICION: 'Edición de la ficha', ENTRADA: 'Entrada',
  AJUSTE: 'Ajuste de inventario', EMBOTELLADO: 'Embotellado', VENTA: 'Venta', VENTA_ANULADA: 'Venta anulada',
  LLENADO: 'Llenado', VACIADO: 'Vaciado', LIMPIEZA: 'Limpieza', TRASIEGO: 'Trasiego', MERMA: 'Merma', RELLENO: 'Relleno',
};
