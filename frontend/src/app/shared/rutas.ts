/** Pantalla de cada tipo de entidad; la clave es el {@code tipo} del escaneo y del panel (TipoCodigo en minúsculas). */
export const RUTA_POR_TIPO: Record<string, string> = {
  barrica: '/barricas',
  botella: '/botellas',
  corcho: '/corchos',
  canula: '/canulas',
  etiqueta: '/etiquetas',
  vino: '/vinos',
  lote: '/lotes',
  material_auxiliar: '/materiales-auxiliares',
  producto_enologico: '/productos-enologicos'
};

export const NOMBRE_POR_TIPO: Record<string, string> = {
  barrica: 'Recipiente', botella: 'Botella', corcho: 'Corcho', canula: 'Cánula', etiqueta: 'Etiqueta',
  vino: 'Vino', lote: 'Lote', material_auxiliar: 'Material auxiliar', producto_enologico: 'Producto enológico'
};
