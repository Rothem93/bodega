/**
 * URL base de la API. Relativa a propósito: en desarrollo `ng serve` reenvía /api al backend (proxy.conf.json) y en
 * producción se sirve el frontend detrás del mismo dominio que la API, así que el build no lleva ningún host fijo.
 * Si el backend estuviera en otro dominio, pon aquí su URL completa y añade ese origen al CORS de SecurityConfig.
 */
export const environment = {
  apiUrl: '/api'
};
