import apiMovil from './api-movil.json';

/**
 * Build de la app híbrida (Capacitor): `ng build -c movil`. Dentro de la app no hay proxy ni mismo dominio, así que
 * la API va con su URL completa, fija al compilar, en `api-movil.json`. Ese fichero lo lee también
 * `capacitor.config.ts` para permitir HTTP sin cifrar solo cuando la URL es `http://`.
 *
 * El valor por defecto, 10.0.2.2, es el Mac visto desde el emulador de Android. En un móvil real pon la URL del
 * servidor (mejor https) y añade el origen de la app al CORS del backend si cambia.
 */
export const environment = {
  apiUrl: apiMovil.apiUrl
};
