import type { CapacitorConfig } from '@capacitor/cli';
import { readFileSync } from 'node:fs';

/** La misma URL que usa el build `movil` de Angular (src/environments/environment.movil.ts). */
const { apiUrl } = JSON.parse(readFileSync('src/environments/api-movil.json', 'utf8')) as { apiUrl: string };
// Un backend http:// (desarrollo con el emulador) necesita tráfico sin cifrar; con https:// se queda desactivado.
const sinCifrar = apiUrl.startsWith('http://');

const config: CapacitorConfig = {
  appId: 'com.molinero.bodega',
  appName: 'Bodega',
  webDir: 'dist/bodega-movil/browser',
  server: {
    cleartext: sinCifrar
  },
  android: {
    allowMixedContent: sinCifrar
  }
};

export default config;
