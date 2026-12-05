/** Entidades con stock: valor de `TipoStock` en el backend, ruta de su API, su pantalla y cómo se cuentan. */
export type TipoStock = 'BARRICA' | 'BOTELLA' | 'CORCHO' | 'CANULA' | 'ETIQUETA' | 'PRODUCTO_ENOLOGICO' | 'MATERIAL_AUXILIAR';

export interface InfoStock { tipo: TipoStock; nombre: string; api: string; unidad: string; enteros: boolean; admiteEntrada: boolean; }

export const TIPOS_STOCK: InfoStock[] = [
  { tipo: 'CORCHO', nombre: 'Corchos', api: 'corchos', unidad: 'uds.', enteros: true, admiteEntrada: true },
  { tipo: 'CANULA', nombre: 'Cánulas', api: 'canulas', unidad: 'uds.', enteros: true, admiteEntrada: true },
  { tipo: 'ETIQUETA', nombre: 'Etiquetas', api: 'etiquetas', unidad: 'uds.', enteros: true, admiteEntrada: true },
  { tipo: 'PRODUCTO_ENOLOGICO', nombre: 'Productos enológicos', api: 'productos-enologicos', unidad: 'uds.', enteros: true, admiteEntrada: true },
  { tipo: 'MATERIAL_AUXILIAR', nombre: 'Materiales auxiliares', api: 'materiales-auxiliares', unidad: 'uds.', enteros: true, admiteEntrada: true },
  { tipo: 'BOTELLA', nombre: 'Botellas', api: 'botellas', unidad: 'botellas', enteros: true, admiteEntrada: true },
  // El vino entra en la barrica con una tarea de llenado; aquí solo se ajusta (merma, recuento).
  { tipo: 'BARRICA', nombre: 'Barricas', api: 'barricas', unidad: 'L', enteros: false, admiteEntrada: false },
];

export function infoStock(tipo: string | null | undefined): InfoStock | undefined {
  return TIPOS_STOCK.find(t => t.tipo === tipo);
}

export const MOTIVOS: Record<string, string> = {
  SALDO_INICIAL: 'Saldo inicial', ALTA: 'Alta', EDICION: 'Edición de la ficha', ENTRADA: 'Entrada',
  AJUSTE: 'Ajuste de inventario', EMBOTELLADO: 'Embotellado', VENTA: 'Venta', VENTA_ANULADA: 'Venta anulada',
  LLENADO: 'Llenado', VACIADO: 'Vaciado', LIMPIEZA: 'Limpieza',
};
